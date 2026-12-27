package com.fitness.booking.repository;

import com.fitness.booking.entity.Instructor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link Instructor} entities.
 */
@ApplicationScoped
public class InstructorRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public Instructor save(Instructor instructor) {
        if (instructor.getId() == null) {
            em.persist(instructor);
            return instructor;
        }
        return em.merge(instructor);
    }

    public Optional<Instructor> findById(Long id) {
        return Optional.ofNullable(em.find(Instructor.class, id));
    }

    public Optional<Instructor> findByUserId(Long userId) {
        List<Instructor> results = em.createQuery(
                        "SELECT i FROM Instructor i WHERE i.user.id = :userId", Instructor.class)
                .setParameter("userId", userId)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public List<Instructor> findAll() {
        return em.createQuery("SELECT i FROM Instructor i ORDER BY i.name ASC", Instructor.class)
                .getResultList();
    }

    public void delete(Instructor instructor) {
        em.remove(em.contains(instructor) ? instructor : em.merge(instructor));
    }
}
