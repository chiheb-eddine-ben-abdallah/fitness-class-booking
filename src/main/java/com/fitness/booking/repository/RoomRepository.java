package com.fitness.booking.repository;

import com.fitness.booking.entity.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/**
 * Persistence repository for {@link Room} entities.
 */
@ApplicationScoped
public class RoomRepository {

    @PersistenceContext(unitName = "fitnessPU")
    private EntityManager em;

    public void setEntityManager(EntityManager em) {
        this.em = em;
    }

    public Room save(Room room) {
        if (room.getId() == null) {
            em.persist(room);
            return room;
        }
        return em.merge(room);
    }

    public Optional<Room> findById(Long id) {
        return Optional.ofNullable(em.find(Room.class, id));
    }

    public Optional<Room> findByName(String name) {
        List<Room> results = em.createQuery(
                        "SELECT r FROM Room r WHERE LOWER(r.name) = LOWER(:name)", Room.class)
                .setParameter("name", name)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public List<Room> findAll() {
        return em.createQuery("SELECT r FROM Room r ORDER BY r.name ASC", Room.class)
                .getResultList();
    }

    public void delete(Room room) {
        em.remove(em.contains(room) ? room : em.merge(room));
    }
}
