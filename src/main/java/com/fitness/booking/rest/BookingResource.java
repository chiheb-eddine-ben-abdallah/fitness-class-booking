package com.fitness.booking.rest;

import com.fitness.booking.service.BookingService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * REST resource for managing member bookings.
 */
@Path("/bookings")
@Produces(MediaType.APPLICATION_JSON)
public class BookingResource {

    @Inject
    private BookingService bookingService;

    public BookingResource() {
    }

    public BookingResource(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @DELETE
    @Path("/{id}")
    public Response cancelBooking(@PathParam("id") Long bookingId, @Context HttpServletRequest httpRequest) {
        ApiPrincipal principal = ClassResource.requirePrincipal(httpRequest);
        bookingService.cancelBooking(bookingId, principal.userId(), principal.role());
        return Response.noContent().build();
    }
}
