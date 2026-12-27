package com.fitness.booking;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Instructor;
import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.Room;
import com.fitness.booking.entity.User;
import com.fitness.booking.rest.ApiAuthFilter;
import com.fitness.booking.rest.ApiPrincipal;
import com.fitness.booking.rest.BookingResource;
import com.fitness.booking.rest.BusinessExceptionMapper;
import com.fitness.booking.rest.ClassResource;
import com.fitness.booking.rest.dto.BookingDto;
import com.fitness.booking.rest.dto.ClassDto;
import com.fitness.booking.rest.dto.ErrorDto;
import com.fitness.booking.rest.dto.RosterDto;
import com.fitness.booking.service.BookingService;
import com.fitness.booking.service.BusinessException;
import com.fitness.booking.service.ClassService;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * Tests the JAX-RS REST layer: HTTP status codes, DTO mapping, and exception mapping.
 */
@ExtendWith(MockitoExtension.class)
class RestApiResourceTest {

    @Mock
    private ClassService classService;
    @Mock
    private BookingService bookingService;
    @Mock
    private ContainerRequestContext requestContext;

    private ClassResource classResource;
    private BookingResource bookingResource;
    private BusinessExceptionMapper exceptionMapper;

    private FitnessClass sampleClass;
    private User sampleMember;

    @BeforeEach
    void setUp() {
        classResource = new ClassResource(classService, bookingService);
        bookingResource = new BookingResource(bookingService);
        exceptionMapper = new BusinessExceptionMapper();

        Instructor instructor = new Instructor("Maya Lin", "Bio", "Yoga", null);
        Room room = new Room("Studio A", 15);
        sampleClass = new FitnessClass(
                "Morning Vinyasa",
                "Flow",
                instructor,
                room,
                LocalDateTime.of(2026, 12, 28, 9, 0),
                LocalDateTime.of(2026, 12, 28, 10, 0),
                15);
        sampleClass.setId(1L);

        sampleMember = new User("alice@fitness.local", "secretHash", "Alice Johnson", Role.MEMBER);
        sampleMember.setId(42L);
    }

    @Test
    void listClasses_returns200AndClassDtos() {
        LocalDate date = LocalDate.of(2026, 12, 28);
        when(classService.findByDate(date)).thenReturn(List.of(sampleClass));
        when(classService.getConfirmedCount(1L)).thenReturn(5L);
        when(classService.getWaitlistCount(1L)).thenReturn(0L);

        Response resp = classResource.listClasses("2026-12-28");

        assertEquals(200, resp.getStatus());
        @SuppressWarnings("unchecked")
        List<ClassDto> body = (List<ClassDto>) resp.getEntity();
        assertEquals(1, body.size());
        assertEquals("Morning Vinyasa", body.get(0).title());
        assertEquals(10L, body.get(0).spotsRemaining());
    }

    @Test
    void bookSpot_returns201AndBookingDto() {
        when(requestContext.getProperty(ApiAuthFilter.REQUEST_PRINCIPAL_PROP))
                .thenReturn(new ApiPrincipal(42L, "alice@fitness.local", Role.MEMBER));
        Booking booking = new Booking(sampleClass, sampleMember, BookingStatus.CONFIRMED, LocalDateTime.now());
        booking.setId(99L);
        when(bookingService.bookClass(1L, 42L)).thenReturn(booking);

        Response resp = classResource.bookSpot(1L, requestContext);

        assertEquals(201, resp.getStatus());
        BookingDto dto = assertInstanceOf(BookingDto.class, resp.getEntity());
        assertEquals(99L, dto.id());
        assertEquals("CONFIRMED", dto.status());
        assertEquals("Alice Johnson", dto.memberName());
    }

    @Test
    void bookSpot_whenFull_mapsConflictTo409() {
        when(requestContext.getProperty(ApiAuthFilter.REQUEST_PRINCIPAL_PROP))
                .thenReturn(new ApiPrincipal(42L, "alice@fitness.local", Role.MEMBER));
        when(bookingService.bookClass(1L, 42L))
                .thenThrow(BusinessException.conflict("Class is full. Please join the waitlist."));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> classResource.bookSpot(1L, requestContext));

        Response mapped = exceptionMapper.toResponse(ex);
        assertEquals(409, mapped.getStatus());
        ErrorDto err = assertInstanceOf(ErrorDto.class, mapped.getEntity());
        assertEquals(409, err.status());
    }

    @Test
    void cancelBooking_returns204() {
        when(requestContext.getProperty(ApiAuthFilter.REQUEST_PRINCIPAL_PROP))
                .thenReturn(new ApiPrincipal(42L, "alice@fitness.local", Role.MEMBER));

        Response resp = bookingResource.cancelBooking(99L, requestContext);

        assertEquals(204, resp.getStatus());
    }

    @Test
    void getRoster_asAdmin_returns200AndRosterDto() {
        when(requestContext.getProperty(ApiAuthFilter.REQUEST_PRINCIPAL_PROP))
                .thenReturn(new ApiPrincipal(1L, "admin@fitness.local", Role.ADMIN));
        Booking b = new Booking(sampleClass, sampleMember, BookingStatus.CONFIRMED, LocalDateTime.now());
        when(classService.getRoster(1L, 1L, Role.ADMIN))
                .thenReturn(new ClassService.RosterView(sampleClass, List.of(b), List.of()));

        Response resp = classResource.getRoster(1L, requestContext);

        assertEquals(200, resp.getStatus());
        RosterDto dto = assertInstanceOf(RosterDto.class, resp.getEntity());
        assertEquals(1, dto.confirmedCount());
        assertEquals("Alice Johnson", dto.confirmedMembers().get(0).fullName());
    }
}
