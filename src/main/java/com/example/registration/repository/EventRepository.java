package com.example.registration.repository;

import com.example.registration.model.Event;
import com.example.registration.model.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    @Query("""
        SELECT e FROM Event e
        WHERE (
            SELECT COUNT(r) FROM Registration r
            WHERE r.occurrence.event = e
              AND r.status = :status
        ) < e.defaultCapacity
        """)
    List<Event> findEventsWithAvailableSeats(@Param("status") RegistrationStatus status);

    default List<Event> findEventsWithAvailableSeats() {
        return findEventsWithAvailableSeats(RegistrationStatus.CONFIRMED);
    }
}