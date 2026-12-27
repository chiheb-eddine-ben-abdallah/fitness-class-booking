package com.fitness.booking.service;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Instructor;
import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.Room;
import com.fitness.booking.entity.WaitlistEntry;
import com.fitness.booking.repository.BookingRepository;
import com.fitness.booking.repository.FitnessClassRepository;
import com.fitness.booking.repository.InstructorRepository;
import com.fitness.booking.repository.RoomRepository;
import com.fitness.booking.repository.WaitlistRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Stateless service for browsing classes, managing schedule/rooms/instructors,
 * and retrieving authorized class rosters.
 */
@Stateless
public class ClassService {

    @Inject
    private FitnessClassRepository fitnessClassRepository;

    @Inject
    private InstructorRepository instructorRepository;

    @Inject
    private RoomRepository roomRepository;

    @Inject
    private BookingRepository bookingRepository;

    @Inject
    private WaitlistRepository waitlistRepository;

    public ClassService() {
    }

    public ClassService(FitnessClassRepository fitnessClassRepository,
                        InstructorRepository instructorRepository,
                        RoomRepository roomRepository,
                        BookingRepository bookingRepository,
                        WaitlistRepository waitlistRepository) {
        this.fitnessClassRepository = fitnessClassRepository;
        this.instructorRepository = instructorRepository;
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.waitlistRepository = waitlistRepository;
    }

    public record RosterView(
            FitnessClass fitnessClass,
            List<Booking> confirmedBookings,
            List<WaitlistEntry> waitlistEntries) {
    }

    public List<FitnessClass> findByDate(LocalDate date) {
        if (date == null) {
            return fitnessClassRepository.findAllOrdered();
        }
        return fitnessClassRepository.findByDate(date);
    }

    public List<FitnessClass> findAll() {
        return fitnessClassRepository.findAllOrdered();
    }

    public FitnessClass findById(Long classId) {
        return fitnessClassRepository.findById(classId)
                .orElseThrow(() -> BusinessException.notFound("Fitness class not found."));
    }

    public long getConfirmedCount(Long classId) {
        return bookingRepository.countConfirmedByClassId(classId);
    }

    public long getWaitlistCount(Long classId) {
        return waitlistRepository.countActiveByClassId(classId);
    }

    public List<Instructor> findAllInstructors() {
        return instructorRepository.findAll();
    }

    public List<Room> findAllRooms() {
        return roomRepository.findAll();
    }

    @Transactional
    public FitnessClass createClass(String title, String description, Long instructorId, Long roomId,
                                    LocalDateTime startTime, LocalDateTime endTime, int capacity, Role actorRole) {
        if (actorRole != Role.ADMIN) {
            throw BusinessException.forbidden("Only administrators can create classes.");
        }
        if (title == null || title.isBlank()) {
            throw BusinessException.validation("Class title is required.");
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw BusinessException.validation("End time must be after start time.");
        }
        if (capacity < 1) {
            throw BusinessException.validation("Capacity must be at least 1.");
        }
        Instructor instructor = instructorRepository.findById(instructorId)
                .orElseThrow(() -> BusinessException.notFound("Instructor not found."));
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> BusinessException.notFound("Room not found."));

        FitnessClass fc = new FitnessClass(
                title.trim(),
                description != null ? description.trim() : "",
                instructor,
                room,
                startTime,
                endTime,
                capacity);
        return fitnessClassRepository.save(fc);
    }

    @Transactional
    public Instructor createInstructor(String name, String specialty, String bio, Role actorRole) {
        if (actorRole != Role.ADMIN) {
            throw BusinessException.forbidden("Only administrators can add instructors.");
        }
        if (name == null || name.isBlank() || specialty == null || specialty.isBlank()) {
            throw BusinessException.validation("Instructor name and specialty are required.");
        }
        Instructor instructor = new Instructor(
                name.trim(),
                bio != null ? bio.trim() : "",
                specialty.trim(),
                null);
        return instructorRepository.save(instructor);
    }

    @Transactional
    public Room createRoom(String name, int defaultCapacity, Role actorRole) {
        if (actorRole != Role.ADMIN) {
            throw BusinessException.forbidden("Only administrators can add rooms.");
        }
        if (name == null || name.isBlank()) {
            throw BusinessException.validation("Room name is required.");
        }
        if (defaultCapacity < 1) {
            throw BusinessException.validation("Default capacity must be at least 1.");
        }
        if (roomRepository.findByName(name.trim()).isPresent()) {
            throw BusinessException.conflict("A room with this name already exists.");
        }
        return roomRepository.save(new Room(name.trim(), defaultCapacity));
    }

    public RosterView getRoster(Long classId, Long actorUserId, Role actorRole) {
        if (actorRole == null || (actorRole != Role.ADMIN && actorRole != Role.INSTRUCTOR)) {
            throw BusinessException.forbidden("Only administrators or instructors can view class rosters.");
        }
        FitnessClass fc = findById(classId);
        if (actorRole == Role.INSTRUCTOR) {
            Long assignedUserId = fc.getInstructor().getUser() != null
                    ? fc.getInstructor().getUser().getId()
                    : null;
            if (assignedUserId == null || !assignedUserId.equals(actorUserId)) {
                throw BusinessException.forbidden("Instructors can only view rosters for their own assigned classes.");
            }
        }
        List<Booking> confirmed = bookingRepository.findConfirmedByClassId(classId);
        List<WaitlistEntry> waitlist = waitlistRepository.findActiveByClassIdOrdered(classId);
        return new RosterView(fc, confirmed, waitlist);
    }

    public List<FitnessClass> findClassesForRoster(Long actorUserId, Role actorRole) {
        if (actorRole == Role.ADMIN) {
            return fitnessClassRepository.findAllOrdered();
        }
        if (actorRole == Role.INSTRUCTOR) {
            return fitnessClassRepository.findByInstructorUserId(actorUserId);
        }
        throw BusinessException.forbidden("Access denied.");
    }
}
