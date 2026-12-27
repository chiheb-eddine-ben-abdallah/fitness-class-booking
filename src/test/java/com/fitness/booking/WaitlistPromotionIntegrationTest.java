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
import com.fitness.booking.repository.InstructorRepository;
import com.fitness.booking.repository.RoomRepository;
import com.fitness.booking.repository.UserRepository;
import com.fitness.booking.repository.WaitlistRepository;
import com.fitness.booking.service.BookingService;
import com.fitness.booking.service.BusinessException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test running real JPQL queries and transactions against H2 ({@code testPU}).
 * Proves the exact waitlist promotion sequence required by the specification.
 */
class WaitlistPromotionIntegrationTest {

    private static EntityManagerFactory emf;
    private EntityManager em;

    private UserRepository userRepository;
    private InstructorRepository instructorRepository;
    private RoomRepository roomRepository;
    private FitnessClassRepository fitnessClassRepository;
    private BookingRepository bookingRepository;
    private WaitlistRepository waitlistRepository;
    private BookingService bookingService;

    @BeforeAll
    static void initFactory() {
        emf = Persistence.createEntityManagerFactory("testPU");
    }

    @AfterAll
    static void closeFactory() {
        if (emf != null) {
            emf.close();
        }
    }

    @BeforeEach
    void setUp() {
        em = emf.createEntityManager();
        userRepository = new UserRepository();
        instructorRepository = new InstructorRepository();
        roomRepository = new RoomRepository();
        fitnessClassRepository = new FitnessClassRepository();
        bookingRepository = new BookingRepository();
        waitlistRepository = new WaitlistRepository();

        userRepository.setEntityManager(em);
        instructorRepository.setEntityManager(em);
        roomRepository.setEntityManager(em);
        fitnessClassRepository.setEntityManager(em);
        bookingRepository.setEntityManager(em);
        waitlistRepository.setEntityManager(em);

        bookingService = new BookingService(
                fitnessClassRepository,
                bookingRepository,
                waitlistRepository,
                userRepository,
                null);
    }

    @Test
    void waitlistPromotionSequence_cancellingOneSpot_promotesA_andShiftsBC() {
        em.getTransaction().begin();

        Instructor instructor = instructorRepository.save(new Instructor("Coach Sam", "HIIT", "Strength", null));
        Room room = roomRepository.save(new Room("Cycle Lab " + System.nanoTime(), 2));

        User confirmed1 = userRepository.save(new User("c1_" + System.nanoTime() + "@test.local", "hash", "Confirmed One", Role.MEMBER));
        User confirmed2 = userRepository.save(new User("c2_" + System.nanoTime() + "@test.local", "hash", "Confirmed Two", Role.MEMBER));
        User memberA = userRepository.save(new User("a_" + System.nanoTime() + "@test.local", "hash", "Member A", Role.MEMBER));
        User memberB = userRepository.save(new User("b_" + System.nanoTime() + "@test.local", "hash", "Member B", Role.MEMBER));
        User memberC = userRepository.save(new User("c_" + System.nanoTime() + "@test.local", "hash", "Member C", Role.MEMBER));

        LocalDate targetDate = LocalDate.now().plusDays(2);
        FitnessClass fc = fitnessClassRepository.save(new FitnessClass(
                "HIIT Capacity 2",
                "Waitlist promotion test class",
                instructor,
                room,
                targetDate.atTime(18, 0),
                targetDate.atTime(18, 45),
                2));

        // 1. Fill class to capacity (2 spots)
        Booking b1 = bookingService.bookClass(fc.getId(), confirmed1.getId());
        bookingService.bookClass(fc.getId(), confirmed2.getId());
        assertEquals(2L, bookingRepository.countConfirmedByClassId(fc.getId()));

        // 2. Add 3 members to the waitlist in order A, B, C with deterministic timestamps
        WaitlistEntry entryA = waitlistRepository.save(new WaitlistEntry(fc, memberA, LocalDateTime.now().minusMinutes(30)));
        WaitlistEntry entryB = waitlistRepository.save(new WaitlistEntry(fc, memberB, LocalDateTime.now().minusMinutes(20)));
        WaitlistEntry entryC = waitlistRepository.save(new WaitlistEntry(fc, memberC, LocalDateTime.now().minusMinutes(10)));

        em.flush();
        em.getTransaction().commit();

        // 3. Cancel 1 confirmed booking in its own atomic transaction
        em.getTransaction().begin();
        BookingService.CancellationResult result = bookingService.cancelBooking(b1.getId(), confirmed1.getId(), Role.MEMBER);
        em.flush();
        em.getTransaction().commit();

        // 4. Assert exact post-conditions
        assertEquals(BookingStatus.CANCELLED, result.cancelledBooking().getStatus());
        assertTrue(result.promotedBooking().isPresent());
        assertEquals(memberA.getId(), result.promotedBooking().get().getMember().getId());

        // Member A is now confirmed
        Optional<Booking> aBooking = bookingRepository.findConfirmedByClassAndMember(fc.getId(), memberA.getId());
        assertTrue(aBooking.isPresent(), "Member A must now have a CONFIRMED booking");

        // Member B is position #1, Member C is position #2
        assertEquals(1, bookingService.getWaitlistPosition(fc.getId(), memberB.getId()));
        assertEquals(2, bookingService.getWaitlistPosition(fc.getId(), memberC.getId()));
        assertEquals(-1, bookingService.getWaitlistPosition(fc.getId(), memberA.getId()));

        WaitlistEntry reloadedA = em.find(WaitlistEntry.class, entryA.getId());
        WaitlistEntry reloadedB = em.find(WaitlistEntry.class, entryB.getId());
        WaitlistEntry reloadedC = em.find(WaitlistEntry.class, entryC.getId());
        assertTrue(reloadedA.isPromoted());
        assertFalse(reloadedB.isPromoted());
        assertFalse(reloadedC.isPromoted());

        // Total confirmed count equals capacity (2)
        assertEquals(2L, bookingRepository.countConfirmedByClassId(fc.getId()));

        // Verify JPQL date query returns the class
        List<FitnessClass> byDate = fitnessClassRepository.findByDate(targetDate);
        assertTrue(byDate.stream().anyMatch(c -> c.getId().equals(fc.getId())));

        em.close();
    }

    @Test
    void cancelledMemberRejoin_whenClassStillFull_placesMemberAtEndOfWaitlist() {
        em.getTransaction().begin();

        Instructor instructor = instructorRepository.save(new Instructor("Coach Taylor", "Spin", "Cycling", null));
        Room room = roomRepository.save(new Room("Spin Studio " + System.nanoTime(), 2));

        User member1 = userRepository.save(new User("m1_" + System.nanoTime() + "@test.local", "hash", "Member 1", Role.MEMBER));
        User member2 = userRepository.save(new User("m2_" + System.nanoTime() + "@test.local", "hash", "Member 2", Role.MEMBER));
        User member3 = userRepository.save(new User("m3_" + System.nanoTime() + "@test.local", "hash", "Member 3", Role.MEMBER));
        User member4 = userRepository.save(new User("m4_" + System.nanoTime() + "@test.local", "hash", "Member 4", Role.MEMBER));

        LocalDate targetDate = LocalDate.now().plusDays(3);
        FitnessClass fc = fitnessClassRepository.save(new FitnessClass(
                "Spin Capacity 2",
                "Rejoin order test",
                instructor,
                room,
                targetDate.atTime(17, 0),
                targetDate.atTime(17, 45),
                2));

        // 1. Fill class to capacity (Member1, Member2)
        Booking b1 = bookingService.bookClass(fc.getId(), member1.getId());
        bookingService.bookClass(fc.getId(), member2.getId());

        // 2. Add Member3 (#1) and Member4 (#2) to waitlist
        waitlistRepository.save(new WaitlistEntry(fc, member3, LocalDateTime.now().minusMinutes(20)));
        waitlistRepository.save(new WaitlistEntry(fc, member4, LocalDateTime.now().minusMinutes(10)));
        em.flush();
        em.getTransaction().commit();

        assertEquals(1, bookingService.getWaitlistPosition(fc.getId(), member3.getId()));
        assertEquals(2, bookingService.getWaitlistPosition(fc.getId(), member4.getId()));

        // 3. Member1 cancels their booking
        em.getTransaction().begin();
        BookingService.CancellationResult cancelResult = bookingService.cancelBooking(b1.getId(), member1.getId(), Role.MEMBER);
        em.flush();
        em.getTransaction().commit();

        // 4. Assert: Member1 CANCELLED, Member3 CONFIRMED, Member4 now waitlist #1
        assertEquals(BookingStatus.CANCELLED, cancelResult.cancelledBooking().getStatus());
        assertTrue(bookingRepository.findConfirmedByClassAndMember(fc.getId(), member1.getId()).isEmpty());
        assertTrue(bookingRepository.findConfirmedByClassAndMember(fc.getId(), member3.getId()).isPresent());
        assertEquals(1, bookingService.getWaitlistPosition(fc.getId(), member4.getId()));

        // 5. Member1 tries to book directly (rejected because full) and rejoins via waitlist
        em.getTransaction().begin();
        BusinessException bookEx = assertThrows(BusinessException.class,
                () -> bookingService.bookClass(fc.getId(), member1.getId()));
        em.getTransaction().rollback();
        assertEquals(BusinessException.ErrorType.CONFLICT, bookEx.getErrorType());

        em.getTransaction().begin();
        WaitlistEntry m1Rejoin = bookingService.joinWaitlist(fc.getId(), member1.getId());
        em.flush();
        em.getTransaction().commit();

        // 6. Assert: Member1 is at position #2 (behind Member4), not #1 and not confirmed
        assertFalse(m1Rejoin.isPromoted());
        assertEquals(1, bookingService.getWaitlistPosition(fc.getId(), member4.getId()));
        assertEquals(2, bookingService.getWaitlistPosition(fc.getId(), member1.getId()));
        assertTrue(bookingRepository.findConfirmedByClassAndMember(fc.getId(), member1.getId()).isEmpty());

        // Duplicate waitlist join is rejected with CONFLICT
        em.getTransaction().begin();
        BusinessException dupEx = assertThrows(BusinessException.class,
                () -> bookingService.joinWaitlist(fc.getId(), member1.getId()));
        em.getTransaction().rollback();
        assertEquals(BusinessException.ErrorType.CONFLICT, dupEx.getErrorType());

        // 7. Total confirmed bookings still equals capacity (2)
        assertEquals(2L, bookingRepository.countConfirmedByClassId(fc.getId()));

        em.close();
    }
}
