package com.fitness.booking.repository;

import com.fitness.booking.entity.WaitlistEntry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link WaitlistEntry} entities.
 */
@ApplicationScoped
public class WaitlistRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public WaitlistEntry save(WaitlistEntry entry) {
        if (entry.getId() == null) {
            em.persist(entry);
            return entry;
        }
        return em.merge(entry);
    }

    /**
     * Returns the earliest non-promoted waitlist entry for a class,
     * ordered deterministically by joinedAt ASC, id ASC.
     */
    public Optional<WaitlistEntry> findNextWaitlistedForClass(Long classId) {
        List<WaitlistEntry> results = em.createQuery(
                        "SELECT w FROM WaitlistEntry w "
                                + "JOIN FETCH w.member "
                                + "WHERE w.fitnessClass.id = :classId AND w.promoted = false "
                                + "ORDER BY w.joinedAt ASC, w.id ASC", WaitlistEntry.class)
                .setParameter("classId", classId)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public List<WaitlistEntry> findActiveByClassIdOrdered(Long classId) {
        return em.createQuery(
                        "SELECT w FROM WaitlistEntry w "
                                + "JOIN FETCH w.member "
                                + "WHERE w.fitnessClass.id = :classId AND w.promoted = false "
                                + "ORDER BY w.joinedAt ASC, w.id ASC", WaitlistEntry.class)
                .setParameter("classId", classId)
                .getResultList();
    }

    public Optional<WaitlistEntry> findActiveByClassAndMember(Long classId, Long memberId) {
        List<WaitlistEntry> results = em.createQuery(
                        "SELECT w FROM WaitlistEntry w "
                                + "WHERE w.fitnessClass.id = :classId "
                                + "AND w.member.id = :memberId "
                                + "AND w.promoted = false", WaitlistEntry.class)
                .setParameter("classId", classId)
                .setParameter("memberId", memberId)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public long countActiveByClassId(Long classId) {
        return em.createQuery(
                        "SELECT COUNT(w) FROM WaitlistEntry w "
                                + "WHERE w.fitnessClass.id = :classId AND w.promoted = false", Long.class)
                .setParameter("classId", classId)
                .getSingleResult();
    }

    public List<WaitlistEntry> findActiveByMemberId(Long memberId) {
        return em.createQuery(
                        "SELECT w FROM WaitlistEntry w "
                                + "JOIN FETCH w.fitnessClass "
                                + "JOIN FETCH w.fitnessClass.instructor "
                                + "JOIN FETCH w.fitnessClass.room "
                                + "WHERE w.member.id = :memberId AND w.promoted = false "
                                + "ORDER BY w.fitnessClass.startTime ASC", WaitlistEntry.class)
                .setParameter("memberId", memberId)
                .getResultList();
    }
}
