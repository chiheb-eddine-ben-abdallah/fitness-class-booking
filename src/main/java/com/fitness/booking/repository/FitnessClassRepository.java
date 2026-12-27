package com.fitness.booking.repository;

import com.fitness.booking.entity.FitnessClass;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link FitnessClass} entities.
 */
@ApplicationScoped
public class FitnessClassRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public FitnessClass save(FitnessClass fitnessClass) {
        if (fitnessClass.getId() == null) {
            em.persist(fitnessClass);
            return fitnessClass;
        }
        return em.merge(fitnessClass);
    }

    public Optional<FitnessClass> findById(Long id) {
        List<FitnessClass> results = em.createQuery(
                        "SELECT fc FROM FitnessClass fc "
                                + "JOIN FETCH fc.instructor "
                                + "JOIN FETCH fc.room "
                                + "WHERE fc.id = :id", FitnessClass.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    /**
     * Acquires a pessimistic write lock on the class row to serialize concurrent
     * bookings, cancellations, and waitlist promotions.
     */
    public Optional<FitnessClass> findByIdForUpdate(Long id) {
        FitnessClass fc = em.find(FitnessClass.class, id, LockModeType.PESSIMISTIC_WRITE);
        return Optional.ofNullable(fc);
    }

    public List<FitnessClass> findByDate(LocalDate date) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        return em.createQuery(
                        "SELECT fc FROM FitnessClass fc "
                                + "JOIN FETCH fc.instructor "
                                + "JOIN FETCH fc.room "
                                + "WHERE fc.startTime >= :startOfDay AND fc.startTime < :endOfDay "
                                + "ORDER BY fc.startTime ASC", FitnessClass.class)
                .setParameter("startOfDay", startOfDay)
                .setParameter("endOfDay", endOfDay)
                .getResultList();
    }

    public List<FitnessClass> findAllOrdered() {
        return em.createQuery(
                        "SELECT fc FROM FitnessClass fc "
                                + "JOIN FETCH fc.instructor "
                                + "JOIN FETCH fc.room "
                                + "ORDER BY fc.startTime ASC", FitnessClass.class)
                .getResultList();
    }

    public List<FitnessClass> findByInstructorUserId(Long userId) {
        return em.createQuery(
                        "SELECT fc FROM FitnessClass fc "
                                + "JOIN FETCH fc.instructor "
                                + "JOIN FETCH fc.room "
                                + "WHERE fc.instructor.user.id = :userId "
                                + "ORDER BY fc.startTime ASC", FitnessClass.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    public void delete(FitnessClass fitnessClass) {
        em.remove(em.contains(fitnessClass) ? fitnessClass : em.merge(fitnessClass));
    }

    public long count() {
        return em.createQuery("SELECT COUNT(fc) FROM FitnessClass fc", Long.class)
                .getSingleResult();
    }
}
