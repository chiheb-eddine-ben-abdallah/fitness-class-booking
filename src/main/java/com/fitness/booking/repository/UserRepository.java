package com.fitness.booking.repository;

import com.fitness.booking.entity.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link User} entities.
 */
@ApplicationScoped
public class UserRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public User save(User user) {
        if (user.getId() == null) {
            em.persist(user);
            return user;
        }
        return em.merge(user);
    }

    public Optional<User> findById(Long id) {
        return Optional.ofNullable(em.find(User.class, id));
    }

    public Optional<User> findByEmail(String email) {
        List<User> results = em.createQuery(
                        "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)", User.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public List<User> findAll() {
        return em.createQuery("SELECT u FROM User u ORDER BY u.fullName ASC", User.class)
                .getResultList();
    }

    public long count() {
        return em.createQuery("SELECT COUNT(u) FROM User u", Long.class)
                .getSingleResult();
    }
}
