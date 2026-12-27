package com.fitness.booking.service;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Instructor;
import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.Room;
import com.fitness.booking.entity.User;
import com.fitness.booking.repository.BookingRepository;
import com.fitness.booking.repository.FitnessClassRepository;
import com.fitness.booking.repository.InstructorRepository;
import com.fitness.booking.repository.RoomRepository;
import com.fitness.booking.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Application-scoped singleton initialized at startup to seed demo data
 * when the database is empty and track booking/promotion metrics.
 */
@Singleton
@Startup
public class AppBootstrap {

    @Inject
    private UserRepository userRepository;

    @Inject
    private InstructorRepository instructorRepository;

    @Inject
    private RoomRepository roomRepository;

    @Inject
    private FitnessClassRepository fitnessClassRepository;

    @Inject
    private BookingRepository bookingRepository;

    @Inject
    private AuthService authService;

    private final AtomicLong totalBookingsCreated = new AtomicLong(0);
    private final AtomicLong totalWaitlistPromotions = new AtomicLong(0);

    @PostConstruct
    public void init() {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = userRepository.save(new User(
                "admin@fitness.local",
                authService.hashPassword("Admin1234!"),
                "Alex Morgan (Admin)",
                Role.ADMIN));

        User instructorUser1 = userRepository.save(new User(
                "maya@fitness.local",
                authService.hashPassword("Coach1234!"),
                "Maya Lin",
                Role.INSTRUCTOR));

        User instructorUser2 = userRepository.save(new User(
                "carlos@fitness.local",
                authService.hashPassword("Coach1234!"),
                "Carlos Rivera",
                Role.INSTRUCTOR));

        User member1 = userRepository.save(new User(
                "alice@fitness.local",
                authService.hashPassword("Member1234!"),
                "Alice Johnson",
                Role.MEMBER));

        User member2 = userRepository.save(new User(
                "bob@fitness.local",
                authService.hashPassword("Member1234!"),
                "Bob Smith",
                Role.MEMBER));

        User member3 = userRepository.save(new User(
                "claire@fitness.local",
                authService.hashPassword("Member1234!"),
                "Claire Dubois",
                Role.MEMBER));

        Instructor maya = instructorRepository.save(new Instructor(
                "Maya Lin",
                "Certified Vinyasa & Mobility specialist with 8 years of studio coaching.",
                "Yoga & Mobility",
                instructorUser1));

        Instructor carlos = instructorRepository.save(new Instructor(
                "Carlos Rivera",
                "Former track athlete focused on high-intensity interval conditioning.",
                "HIIT & Spin",
                instructorUser2));

        Room studioA = roomRepository.save(new Room("Studio A - Zenith", 15));
        Room studioB = roomRepository.save(new Room("Studio B - Cycle Lab", 2));

        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);

        FitnessClass yoga = fitnessClassRepository.save(new FitnessClass(
                "Morning Vinyasa Flow",
                "Energizing 60-minute flow focused on breath and core stability.",
                maya,
                studioA,
                today.atTime(9, 0),
                today.atTime(10, 0),
                15));

        FitnessClass hiit = fitnessClassRepository.save(new FitnessClass(
                "Express HIIT Burn",
                "Small-group 45-minute conditioning session (2 spots for waitlist demo).",
                carlos,
                studioB,
                today.atTime(18, 0),
                today.atTime(18, 45),
                2));

        fitnessClassRepository.save(new FitnessClass(
                "Power Spin & Core",
                "High-cadence indoor cycling followed by 15 minutes of core work.",
                carlos,
                studioA,
                tomorrow.atTime(8, 30),
                tomorrow.atTime(9, 30),
                15));

        // Fill the 2-spot HIIT class so waitlist behavior can be tested immediately
        bookingRepository.save(new Booking(hiit, member1, BookingStatus.CONFIRMED, LocalDateTime.now().minusHours(2)));
        bookingRepository.save(new Booking(hiit, member2, BookingStatus.CONFIRMED, LocalDateTime.now().minusHours(1)));
        bookingRepository.save(new Booking(yoga, member3, BookingStatus.CONFIRMED, LocalDateTime.now().minusHours(3)));
        totalBookingsCreated.addAndGet(3);
    }

    public void recordBookingCreated() {
        totalBookingsCreated.incrementAndGet();
    }

    public void recordWaitlistPromotion() {
        totalWaitlistPromotions.incrementAndGet();
    }

    public long getTotalBookingsCreated() {
        return totalBookingsCreated.get();
    }

    public long getTotalWaitlistPromotions() {
        return totalWaitlistPromotions.get();
    }
}
