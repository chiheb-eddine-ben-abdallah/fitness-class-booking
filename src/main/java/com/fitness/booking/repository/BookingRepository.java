package com.fitness.booking.repository;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link Booking} entities.
 */
@ApplicationScoped
public class BookingRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public Booking save(Booking booking) {
        if (booking.getId() == null) {
            em.persist(booking);
            return booking;
        }
        return em.merge(booking);
    }

    public Optional<Booking> findById(Long id) {
        List<Booking> results = em.createQuery(
                        "SELECT b FROM Booking b "
                                + "JOIN FETCH b.fitnessClass "
                                + "JOIN FETCH b.fitnessClass.instructor "
                                + "JOIN FETCH b.fitnessClass.room "
                                + "JOIN FETCH b.member "
                                + "WHERE b.id = :id", Booking.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public long countConfirmedByClassId(Long classId) {
        return em.createQuery(
                        "SELECT COUNT(b) FROM Booking b "
                                + "WHERE b.fitnessClass.id = :classId AND b.status = :status", Long.class)
                .setParameter("classId", classId)
                .setParameter("status", BookingStatus.CONFIRMED)
                .getSingleResult();
    }

    public Optional<Booking> findConfirmedByClassAndMember(Long classId, Long memberId) {
        List<Booking> results = em.createQuery(
                        "SELECT b FROM Booking b "
                                + "WHERE b.fitnessClass.id = :classId "
                                + "AND b.member.id = :memberId "
                                + "AND b.status = :status", Booking.class)
                .setParameter("classId", classId)
                .setParameter("memberId", memberId)
                .setParameter("status", BookingStatus.CONFIRMED)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public List<Booking> findConfirmedByClassId(Long classId) {
        return em.createQuery(
                        "SELECT b FROM Booking b "
                                + "JOIN FETCH b.member "
                                + "WHERE b.fitnessClass.id = :classId AND b.status = :status "
                                + "ORDER BY b.bookedAt ASC, b.id ASC", Booking.class)
                .setParameter("classId", classId)
                .setParameter("status", BookingStatus.CONFIRMED)
                .getResultList();
    }

    public List<Booking> findByMemberId(Long memberId) {
        return em.createQuery(
                        "SELECT b FROM Booking b "
                                + "JOIN FETCH b.fitnessClass "
                                + "JOIN FETCH b.fitnessClass.instructor "
                                + "JOIN FETCH b.fitnessClass.room "
                                + "WHERE b.member.id = :memberId "
                                + "ORDER BY b.fitnessClass.startTime ASC, b.bookedAt DESC", Booking.class)
                .setParameter("memberId", memberId)
                .getResultList();
    }
}
