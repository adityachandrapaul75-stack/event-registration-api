package com.example.registration.repository;

import com.example.registration.model.Registration;
import com.example.registration.model.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByUser_IdAndOccurrence_IdAndStatusIn(
            Long userId,
            Long occurrenceId,
            Collection<RegistrationStatus> statuses
    );

    long countByOccurrence_IdAndStatusIn(
            Long occurrenceId,
            Collection<RegistrationStatus> statuses
    );

    List<Registration> findByUser_IdOrderByRegisteredAtDesc(Long userId);

    List<Registration> findByOccurrence_IdOrderByRegisteredAtAsc(Long occurrenceId);

    @Modifying
    @Query("""
            UPDATE Registration r
               SET r.status = :expiredStatus
             WHERE r.status = :pendingStatus
               AND r.expiresAt IS NOT NULL
               AND r.expiresAt <= :now
            """)
    int markExpiredBefore(
            @Param("pendingStatus") RegistrationStatus pendingStatus,
            @Param("expiredStatus") RegistrationStatus expiredStatus,
            @Param("now") LocalDateTime now
    );

    @Modifying
    @Query("""
            UPDATE Registration r
               SET r.status = :expiredStatus
             WHERE r.occurrence.id = :occurrenceId
               AND r.status = :pendingStatus
               AND r.expiresAt IS NOT NULL
               AND r.expiresAt <= :now
            """)
    int markExpiredForOccurrenceBefore(
            @Param("occurrenceId") Long occurrenceId,
            @Param("pendingStatus") RegistrationStatus pendingStatus,
            @Param("expiredStatus") RegistrationStatus expiredStatus,
            @Param("now") LocalDateTime now
    );
}