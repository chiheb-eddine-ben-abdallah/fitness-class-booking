package com.fitness.booking;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Instructor;
import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.Room;
import com.fitness.booking.entity.User;
import com.fitness.booking.entity.WaitlistEntry;
import com.fitness.booking.repository.BookingRepository;
import com.fitness.booking.repository.FitnessClassRepository;
import com.fitness.booking.repository.UserRepository;
import com.fitness.booking.repository.WaitlistRepository;
import com.fitness.booking.service.AppBootstrap;
import com.fitness.booking.service.BookingService;
import com.fitness.booking.service.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link BookingService} using Mockito to isolate repositories.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceUnitTest {

    @Mock
    private FitnessClassRepository fitnessClassRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private WaitlistRepository waitlistRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AppBootstrap appBootstrap;

    private BookingService bookingService;
    private FitnessClass fitnessClass;
    private User member;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(
                fitnessClassRepository,
                bookingRepository,
                waitlistRepository,
                userRepository,
                appBootstrap);

        Instructor instructor = new Instructor("Maya Lin", "Yoga", "Vinyasa", null);
        Room room = new Room("Studio A", 2);
        fitnessClass = new FitnessClass(
                "Morning Flow",
                "Yoga",
                instructor,
                room,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(1).plusHours(1),
                2);
        fitnessClass.setId(10L);

        member = new User("alice@fitness.local", "hash", "Alice", Role.MEMBER);
        member.setId(100L);
    }

    @Test
    void bookClass_whenSpotsAvailable_createsConfirmedBooking() {
        when(fitnessClassRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(fitnessClass));
        when(userRepository.findById(100L)).thenReturn(Optional.of(member));
        when(bookingRepository.findConfirmedByClassAndMember(10L, 100L)).thenReturn(Optional.empty());
        when(bookingRepository.countConfirmedByClassId(10L)).thenReturn(1L);
        when(waitlistRepository.findActiveByClassAndMember(10L, 100L)).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(500L);
            return b;
        });

        Booking result = bookingService.bookClass(10L, 100L);

        assertEquals(BookingStatus.CONFIRMED, result.getStatus());
        assertEquals(500L, result.getId());
        verify(appBootstrap).recordBookingCreated();
    }

    @Test
    void bookClass_whenFull_throwsConflictException() {
        when(fitnessClassRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(fitnessClass));
        when(userRepository.findById(100L)).thenReturn(Optional.of(member));
        when(bookingRepository.findConfirmedByClassAndMember(10L, 100L)).thenReturn(Optional.empty());
        when(bookingRepository.countConfirmedByClassId(10L)).thenReturn(2L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bookingService.bookClass(10L, 100L));

        assertEquals(BusinessException.ErrorType.CONFLICT, ex.getErrorType());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void joinWaitlist_whenClassHasOpenSpots_throwsConflictException() {
        when(fitnessClassRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(fitnessClass));
        when(userRepository.findById(100L)).thenReturn(Optional.of(member));
        when(bookingRepository.findConfirmedByClassAndMember(10L, 100L)).thenReturn(Optional.empty());
        when(waitlistRepository.findActiveByClassAndMember(10L, 100L)).thenReturn(Optional.empty());
        when(bookingRepository.countConfirmedByClassId(10L)).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bookingService.joinWaitlist(10L, 100L));

        assertEquals(BusinessException.ErrorType.CONFLICT, ex.getErrorType());
    }

    @Test
    void cancelBooking_byNonOwnerMember_throwsForbiddenException() {
        Booking booking = new Booking(fitnessClass, member, BookingStatus.CONFIRMED, LocalDateTime.now());
        booking.setId(77L);
        when(bookingRepository.findById(77L)).thenReturn(Optional.of(booking));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bookingService.cancelBooking(77L, 999L, Role.MEMBER));

        assertEquals(BusinessException.ErrorType.FORBIDDEN, ex.getErrorType());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelBooking_whenWaitlistNonEmpty_promotesEarliestMember() {
        Booking existing = new Booking(fitnessClass, member, BookingStatus.CONFIRMED, LocalDateTime.now());
        existing.setId(77L);

        User waitlistedUser = new User("bob@fitness.local", "hash", "Bob", Role.MEMBER);
        waitlistedUser.setId(200L);
        WaitlistEntry entry = new WaitlistEntry(fitnessClass, waitlistedUser, LocalDateTime.now().minusMinutes(5));
        entry.setId(300L);

        when(bookingRepository.findById(77L)).thenReturn(Optional.of(existing));
        when(fitnessClassRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(fitnessClass));
        when(bookingRepository.countConfirmedByClassId(10L)).thenReturn(1L);
        when(waitlistRepository.findNextWaitlistedForClass(10L)).thenReturn(Optional.of(entry));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        when(waitlistRepository.save(any(WaitlistEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingService.CancellationResult result = bookingService.cancelBooking(77L, 100L, Role.MEMBER);

        assertEquals(BookingStatus.CANCELLED, result.cancelledBooking().getStatus());
        assertTrue(result.promotedBooking().isPresent());
        assertEquals(200L, result.promotedBooking().get().getMember().getId());
        assertTrue(entry.isPromoted());
        verify(appBootstrap).recordWaitlistPromotion();
    }

    @Test
    void cancelBooking_whenPromotionFails_propagatesExceptionForRollback() {
        Booking existing = new Booking(fitnessClass, member, BookingStatus.CONFIRMED, LocalDateTime.now());
        existing.setId(77L);

        User waitlistedUser = new User("bob@fitness.local", "hash", "Bob", Role.MEMBER);
        waitlistedUser.setId(200L);
        WaitlistEntry entry = new WaitlistEntry(fitnessClass, waitlistedUser, LocalDateTime.now().minusMinutes(5));
        entry.setId(300L);

        when(bookingRepository.findById(77L)).thenReturn(Optional.of(existing));
        when(fitnessClassRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(fitnessClass));
        when(bookingRepository.countConfirmedByClassId(10L)).thenReturn(1L);
        when(waitlistRepository.findNextWaitlistedForClass(10L)).thenReturn(Optional.of(entry));
        when(bookingRepository.save(existing)).thenReturn(existing);
        when(waitlistRepository.save(entry)).thenThrow(new RuntimeException("Simulated DB failure"));

        assertThrows(RuntimeException.class,
                () -> bookingService.cancelBooking(77L, 100L, Role.MEMBER));
    }
}
