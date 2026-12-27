package com.fitness.booking.service;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.User;
import com.fitness.booking.entity.WaitlistEntry;
import com.fitness.booking.repository.BookingRepository;
import com.fitness.booking.repository.FitnessClassRepository;
import com.fitness.booking.repository.UserRepository;
import com.fitness.booking.repository.WaitlistRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Core booking and waitlist service.
 * Enforces atomic cancellation + FIFO waitlist promotion inside a single JTA transaction
 * using {@code LockModeType.PESSIMISTIC_WRITE} on the {@link FitnessClass} row.
 */
@Stateless
public class BookingService {

    @Inject
    private FitnessClassRepository fitnessClassRepository;

    @Inject
    private BookingRepository bookingRepository;

    @Inject
    private WaitlistRepository waitlistRepository;

    @Inject
    private UserRepository userRepository;

    @Inject
    private AppBootstrap appBootstrap;

    public BookingService() {
    }

    public BookingService(FitnessClassRepository fitnessClassRepository,
                          BookingRepository bookingRepository,
                          WaitlistRepository waitlistRepository,
                          UserRepository userRepository,
                          AppBootstrap appBootstrap) {
        this.fitnessClassRepository = fitnessClassRepository;
        this.bookingRepository = bookingRepository;
        this.waitlistRepository = waitlistRepository;
        this.userRepository = userRepository;
        this.appBootstrap = appBootstrap;
    }

    public record CancellationResult(Booking cancelledBooking, Optional<Booking> promotedBooking) {
    }

    public record WaitlistPositionView(WaitlistEntry entry, int position) {
    }

    @Transactional
    public Booking bookClass(Long classId, Long memberId) {
        FitnessClass fc = fitnessClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> BusinessException.notFound("Fitness class not found."));
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> BusinessException.notFound("Member not found."));

        if (bookingRepository.findConfirmedByClassAndMember(classId, memberId).isPresent()) {
            throw BusinessException.conflict("You already have a confirmed booking for this class.");
        }

        long confirmedCount = bookingRepository.countConfirmedByClassId(classId);
        if (confirmedCount >= fc.getCapacity()) {
            throw BusinessException.conflict("Class is full. Please join the waitlist.");
        }

        // If the member was previously on the waitlist, mark that entry promoted/resolved
        waitlistRepository.findActiveByClassAndMember(classId, memberId)
                .ifPresent(entry -> {
                    entry.setPromoted(true);
                    waitlistRepository.save(entry);
                });

        Booking booking = bookingRepository.save(
                new Booking(fc, member, BookingStatus.CONFIRMED, LocalDateTime.now()));
        if (appBootstrap != null) {
            appBootstrap.recordBookingCreated();
        }
        return booking;
    }

    @Transactional
    public WaitlistEntry joinWaitlist(Long classId, Long memberId) {
        FitnessClass fc = fitnessClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> BusinessException.notFound("Fitness class not found."));
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> BusinessException.notFound("Member not found."));

        if (bookingRepository.findConfirmedByClassAndMember(classId, memberId).isPresent()) {
            throw BusinessException.conflict("You already have a confirmed booking for this class.");
        }
        if (waitlistRepository.findActiveByClassAndMember(classId, memberId).isPresent()) {
            throw BusinessException.conflict("You are already on the waitlist for this class.");
        }

        long confirmedCount = bookingRepository.countConfirmedByClassId(classId);
        if (confirmedCount < fc.getCapacity()) {
            throw BusinessException.conflict("Class has open spots; book directly instead of joining the waitlist.");
        }

        return waitlistRepository.save(new WaitlistEntry(fc, member, LocalDateTime.now()));
    }

    /**
     * Atomically cancels a confirmed booking and promotes the earliest waitlisted member
     * (ordered by {@code joinedAt ASC, id ASC}) in a single transaction.
     *
     * <p>Acquires {@code PESSIMISTIC_WRITE} on the {@link FitnessClass} row before mutating
     * the booking or querying the waitlist so concurrent cancellations cannot double-promote
     * or skip the head of the queue.
     */
    @Transactional
    public CancellationResult cancelBooking(Long bookingId, Long actorUserId, Role actorRole) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> BusinessException.notFound("Booking not found."));

        boolean isAdmin = actorRole == Role.ADMIN;
        boolean isOwner = actorUserId != null && booking.getMember().getId().equals(actorUserId);
        if (!isAdmin && !isOwner) {
            throw BusinessException.forbidden("You are not authorized to cancel this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw BusinessException.conflict("Booking is already cancelled.");
        }

        Long classId = booking.getFitnessClass().getId();
        FitnessClass lockedClass = fitnessClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> BusinessException.notFound("Fitness class not found."));

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        long remainingConfirmed = bookingRepository.countConfirmedByClassId(classId);
        Optional<Booking> promotedBooking = Optional.empty();

        if (remainingConfirmed < lockedClass.getCapacity()) {
            Optional<WaitlistEntry> nextOpt = waitlistRepository.findNextWaitlistedForClass(classId);
            if (nextOpt.isPresent()) {
                WaitlistEntry nextEntry = nextOpt.get();
                nextEntry.setPromoted(true);
                waitlistRepository.save(nextEntry);

                Booking created = bookingRepository.save(new Booking(
                        lockedClass,
                        nextEntry.getMember(),
                        BookingStatus.CONFIRMED,
                        LocalDateTime.now()));
                promotedBooking = Optional.of(created);

                if (appBootstrap != null) {
                    appBootstrap.recordBookingCreated();
                    appBootstrap.recordWaitlistPromotion();
                }
            }
        }

        return new CancellationResult(booking, promotedBooking);
    }

    public List<Booking> getMemberBookings(Long memberId) {
        return bookingRepository.findByMemberId(memberId);
    }

    public List<WaitlistPositionView> getMemberWaitlistPositions(Long memberId) {
        List<WaitlistEntry> myEntries = waitlistRepository.findActiveByMemberId(memberId);
        List<WaitlistPositionView> views = new ArrayList<>(myEntries.size());
        for (WaitlistEntry entry : myEntries) {
            List<WaitlistEntry> ordered = waitlistRepository.findActiveByClassIdOrdered(entry.getFitnessClass().getId());
            int position = 1;
            for (int i = 0; i < ordered.size(); i++) {
                if (ordered.get(i).getId().equals(entry.getId())) {
                    position = i + 1;
                    break;
                }
            }
            views.add(new WaitlistPositionView(entry, position));
        }
        return views;
    }

    public int getWaitlistPosition(Long classId, Long memberId) {
        List<WaitlistEntry> ordered = waitlistRepository.findActiveByClassIdOrdered(classId);
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).getMember().getId().equals(memberId)) {
                return i + 1;
            }
        }
        return -1;
    }
}
