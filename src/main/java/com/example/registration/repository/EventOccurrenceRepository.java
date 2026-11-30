package com.example.registration.repository;

import com.example.registration.model.EventOccurrence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EventOccurrenceRepository extends JpaRepository<EventOccurrence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM EventOccurrence o JOIN FETCH o.event WHERE o.id = :occurrenceId")
    Optional<EventOccurrence> findByIdForUpdate(@Param("occurrenceId") Long occurrenceId);
}