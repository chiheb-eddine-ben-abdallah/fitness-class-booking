package com.fitness.booking.rest;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.WaitlistEntry;
import com.fitness.booking.rest.dto.BookingDto;
import com.fitness.booking.rest.dto.ClassDto;
import com.fitness.booking.rest.dto.RosterDto;
import com.fitness.booking.rest.dto.RosterMemberDto;
import com.fitness.booking.rest.dto.WaitlistDto;
import com.fitness.booking.service.BookingService;
import com.fitness.booking.service.BusinessException;
import com.fitness.booking.service.ClassService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * REST resource for browsing classes, booking spots, joining waitlists, and viewing rosters.
 */
@Path("/classes")
@Produces(MediaType.APPLICATION_JSON)
public class ClassResource {

    @Inject
    private ClassService classService;

    @Inject
    private BookingService bookingService;

    public ClassResource() {
    }

    public ClassResource(ClassService classService, BookingService bookingService) {
        this.classService = classService;
        this.bookingService = bookingService;
    }

    @GET
    public Response listClasses(@QueryParam("date") String dateParam) {
        LocalDate date = null;
        if (dateParam != null && !dateParam.isBlank()) {
            try {
                date = LocalDate.parse(dateParam.trim());
            } catch (DateTimeParseException ex) {
                throw BusinessException.validation("Invalid date format. Expected YYYY-MM-DD.");
            }
        }

        List<FitnessClass> classes = classService.findByDate(date);
        List<ClassDto> dtos = new ArrayList<>(classes.size());
        for (FitnessClass fc : classes) {
            long confirmed = classService.getConfirmedCount(fc.getId());
            long waitlisted = classService.getWaitlistCount(fc.getId());
            long remaining = Math.max(0, fc.getCapacity() - confirmed);
            dtos.add(new ClassDto(
                    fc.getId(),
                    fc.getTitle(),
                    fc.getDescription(),
                    fc.getInstructor().getName(),
                    fc.getRoom().getName(),
                    fc.getStartTime().toString(),
                    fc.getEndTime().toString(),
                    fc.getCapacity(),
                    confirmed,
                    waitlisted,
                    remaining));
        }
        return Response.ok(dtos).build();
    }

    @POST
    @Path("/{id}/bookings")
    public Response bookSpot(@PathParam("id") Long classId, @Context ContainerRequestContext requestContext) {
        ApiPrincipal principal = requirePrincipal(requestContext);
        Booking booking = bookingService.bookClass(classId, principal.userId());
        BookingDto dto = new BookingDto(
                booking.getId(),
                booking.getFitnessClass().getId(),
                booking.getFitnessClass().getTitle(),
                booking.getMember().getId(),
                booking.getMember().getFullName(),
                booking.getStatus().name(),
                booking.getBookedAt().toString());
        return Response.status(Response.Status.CREATED).entity(dto).build();
    }

    @POST
    @Path("/{id}/waitlist")
    public Response joinWaitlist(@PathParam("id") Long classId, @Context ContainerRequestContext requestContext) {
        ApiPrincipal principal = requirePrincipal(requestContext);
        WaitlistEntry entry = bookingService.joinWaitlist(classId, principal.userId());
        int position = bookingService.getWaitlistPosition(classId, principal.userId());
        WaitlistDto dto = new WaitlistDto(
                entry.getId(),
                entry.getFitnessClass().getId(),
                entry.getFitnessClass().getTitle(),
                entry.getMember().getId(),
                entry.getMember().getFullName(),
                entry.getJoinedAt().toString(),
                position);
        return Response.status(Response.Status.CREATED).entity(dto).build();
    }

    @GET
    @Path("/{id}/roster")
    public Response getRoster(@PathParam("id") Long classId, @Context ContainerRequestContext requestContext) {
        ApiPrincipal principal = requirePrincipal(requestContext);
        ClassService.RosterView roster = classService.getRoster(classId, principal.userId(), principal.role());

        List<RosterMemberDto> confirmedDtos = new ArrayList<>();
        for (Booking b : roster.confirmedBookings()) {
            confirmedDtos.add(new RosterMemberDto(
                    b.getMember().getId(),
                    b.getMember().getFullName(),
                    b.getMember().getEmail(),
                    b.getBookedAt().toString(),
                    null));
        }

        List<RosterMemberDto> waitlistDtos = new ArrayList<>();
        List<WaitlistEntry> waitlistEntries = roster.waitlistEntries();
        for (int i = 0; i < waitlistEntries.size(); i++) {
            WaitlistEntry w = waitlistEntries.get(i);
            waitlistDtos.add(new RosterMemberDto(
                    w.getMember().getId(),
                    w.getMember().getFullName(),
                    w.getMember().getEmail(),
                    w.getJoinedAt().toString(),
                    i + 1));
        }

        RosterDto dto = new RosterDto(
                roster.fitnessClass().getId(),
                roster.fitnessClass().getTitle(),
                roster.fitnessClass().getCapacity(),
                confirmedDtos.size(),
                confirmedDtos,
                waitlistDtos);
        return Response.ok(dto).build();
    }

    static ApiPrincipal requirePrincipal(ContainerRequestContext requestContext) {
        Object prop = requestContext != null
                ? requestContext.getProperty(ApiAuthFilter.REQUEST_PRINCIPAL_PROP)
                : null;
        if (prop instanceof ApiPrincipal principal) {
            return principal;
        }
        throw BusinessException.unauthorized("Authentication required.");
    }
}
