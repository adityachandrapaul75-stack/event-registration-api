package com.example.registration.service;

import com.example.registration.model.Event;
import com.example.registration.model.EventOccurrence;
import com.example.registration.model.Registration;
import com.example.registration.model.RegistrationStatus;
import com.example.registration.model.User;
import com.example.registration.repository.EventOccurrenceRepository;
import com.example.registration.repository.RegistrationRepository;
import com.example.registration.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class RegistrationService {

    private static final Set<RegistrationStatus> ACTIVE_STATUSES =
            EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED);
    private static final int DEFAULT_PAYMENT_DEADLINE_HOURS = 24;

    private final RegistrationRepository registrationRepository;
    private final EventOccurrenceRepository eventOccurrenceRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public RegistrationService(
            RegistrationRepository registrationRepository,
            EventOccurrenceRepository eventOccurrenceRepository,
            UserRepository userRepository,
            Clock clock) {
        this.registrationRepository = registrationRepository;
        this.eventOccurrenceRepository = eventOccurrenceRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public Registration registerForOccurrence(Long userId, Long occurrenceId) {
        LocalDateTime now = utcNow();
        User currentUser = getVerifiedActiveUser(userId);

        EventOccurrence occurrence = eventOccurrenceRepository.findByIdForUpdate(occurrenceId)
                .orElseThrow(() -> new IllegalArgumentException("Event occurrence not found: " + occurrenceId));

        Event event = occurrence.getEvent();
        if (event == null || !"PUBLISHED".equals(event.getStatus())) {
            throw new IllegalStateException("Registration is only allowed for published events.");
        }
        if (!Boolean.TRUE.equals(event.getRegistrationRequired())) {
            throw new IllegalStateException("Registration is not enabled for this event.");
        }
        if (!"SCHEDULED".equals(occurrence.getStatus())) {
            throw new IllegalStateException("Event occurrence is not scheduled.");
        }

        LocalDateTime registrationCloseAt = resolveRegistrationCloseAt(event, occurrence);
        if (registrationCloseAt != null && !now.isBefore(registrationCloseAt)) {
            throw new IllegalStateException("Registration is closed for this occurrence.");
        }

        registrationRepository.markExpiredForOccurrenceBefore(
                occurrence.getId(),
                RegistrationStatus.PENDING,
                RegistrationStatus.EXPIRED,
                now
        );

        if (registrationRepository.existsByUser_IdAndOccurrence_IdAndStatusIn(
                currentUser.getId(), occurrence.getId(), ACTIVE_STATUSES)) {
            throw new IllegalStateException("Active registration already exists for this occurrence.");
        }

        Integer effectiveCapacity = resolveEffectiveCapacity(event, occurrence);
        if (effectiveCapacity != null) {
            long activeCount = registrationRepository.countByOccurrence_IdAndStatusIn(
                    occurrence.getId(), ACTIVE_STATUSES);
            if (activeCount >= effectiveCapacity) {
                throw new IllegalStateException("Event occurrence is at full capacity.");
            }
        }

        boolean isPaid = Boolean.TRUE.equals(event.getIsPaid())
                || (event.getPrice() != null && event.getPrice().compareTo(BigDecimal.ZERO) > 0);

        Registration registration = new Registration();
        registration.setUser(currentUser);
        registration.setOccurrence(occurrence);
        registration.setRegisteredAt(now);

        if (isPaid) {
            int deadlineHours = (event.getPaymentDeadlineHours() != null && event.getPaymentDeadlineHours() > 0)
                    ? event.getPaymentDeadlineHours()
                    : DEFAULT_PAYMENT_DEADLINE_HOURS;
            registration.setStatus(RegistrationStatus.PENDING);
            registration.setExpiresAt(now.plusHours(deadlineHours));
        } else {
            registration.setStatus(RegistrationStatus.CONFIRMED);
            registration.setConfirmedAt(now);
        }

        return registrationRepository.save(registration);
    }

    @Transactional
    public Registration confirmRegistration(Long actorUserId, Long registrationId) {
        LocalDateTime now = utcNow();
        User currentUser = getVerifiedActiveUser(actorUserId);

        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found: " + registrationId));

        EventOccurrence occurrence = eventOccurrenceRepository.findByIdForUpdate(registration.getOccurrence().getId())
                .orElseThrow(() -> new IllegalArgumentException("Event occurrence not found"));

        if (!isEventCreator(currentUser, occurrence)) {
            throw new SecurityException("Only the event organizer can manually confirm registrations.");
        }

        if (registration.getStatus() == RegistrationStatus.PENDING
                && registration.getExpiresAt() != null
                && !registration.getExpiresAt().isAfter(now)) {
            registration.setStatus(RegistrationStatus.EXPIRED);
            return registrationRepository.save(registration);
        }

        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new IllegalStateException("Only PENDING registrations can be confirmed.");
        }

        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setConfirmedAt(now);
        registration.setConfirmedBy(currentUser);
        registration.setExpiresAt(null);
        return registrationRepository.save(registration);
    }

    @Transactional
    public Registration cancelRegistration(Long actorUserId, Long registrationId, String cancellationReason) {
        LocalDateTime now = utcNow();
        User currentUser = getVerifiedActiveUser(actorUserId);

        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found: " + registrationId));

        EventOccurrence occurrence = registration.getOccurrence();
        boolean isOwner = registration.getUser() != null
                && registration.getUser().getId().equals(currentUser.getId());
        boolean isOrganizer = isEventCreator(currentUser, occurrence);

        if (!isOwner && !isOrganizer) {
            throw new SecurityException("Not authorized to cancel this registration.");
        }

        if (registration.getStatus() == RegistrationStatus.PENDING
                && registration.getExpiresAt() != null
                && !registration.getExpiresAt().isAfter(now)) {
            registration.setStatus(RegistrationStatus.EXPIRED);
            return registrationRepository.save(registration);
        }

        if (registration.getStatus() == RegistrationStatus.CANCELLED
                || registration.getStatus() == RegistrationStatus.EXPIRED) {
            throw new IllegalStateException("Registration is already " + registration.getStatus() + ".");
        }

        if (isOrganizer && !isOwner) {
            if (occurrence.getStartDatetime() != null && !now.isBefore(occurrence.getStartDatetime())) {
                throw new IllegalStateException("Organizers cannot cancel individual registrations after occurrence start.");
            }
            if (cancellationReason == null || cancellationReason.isBlank()) {
                throw new IllegalArgumentException("Cancellation reason is required when organizer cancels a registration.");
            }
            registration.setCancelledBy(currentUser);
            registration.setCancellationReason(cancellationReason.trim());
        } else if (occurrence.getEvent() != null) {
            LocalDateTime cancelCloseAt = resolveCancellationCloseAt(occurrence.getEvent(), occurrence);
            if (cancelCloseAt != null && !now.isBefore(cancelCloseAt)) {
                throw new IllegalStateException("Cancellation window has closed for this occurrence.");
            }
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setCancelledAt(now);
        return registrationRepository.save(registration);
    }

    @Transactional(readOnly = true)
    public List<Registration> getRegistrationsForUser(Long userId) {
        User currentUser = getVerifiedActiveUser(userId);
        return registrationRepository.findByUser_IdOrderByRegisteredAtDesc(currentUser.getId());
    }

    @Transactional
    public int expireOverdueRegistrations() {
        return registrationRepository.markExpiredBefore(
                RegistrationStatus.PENDING,
                RegistrationStatus.EXPIRED,
                utcNow()
        );
    }

    private Integer resolveEffectiveCapacity(Event event, EventOccurrence occurrence) {
        if (occurrence.getCapacityOverride() != null) {
            return occurrence.getCapacityOverride() == 0 ? null : occurrence.getCapacityOverride();
        }
        return event.getDefaultCapacity();
    }

    private LocalDateTime resolveRegistrationCloseAt(Event event, EventOccurrence occurrence) {
        if (occurrence.getRegistrationCloseAtOverride() != null) {
            return occurrence.getRegistrationCloseAtOverride();
        }
        if (event.getRegistrationCloseHoursBefore() != null && occurrence.getStartDatetime() != null) {
            return occurrence.getStartDatetime().minusHours(event.getRegistrationCloseHoursBefore());
        }
        return null;
    }

    private LocalDateTime resolveCancellationCloseAt(Event event, EventOccurrence occurrence) {
        if (occurrence.getCancellationCloseAtOverride() != null) {
            return occurrence.getCancellationCloseAtOverride();
        }
        if (event.getCancellationCloseHoursBefore() != null && occurrence.getStartDatetime() != null) {
            return occurrence.getStartDatetime().minusHours(event.getCancellationCloseHoursBefore());
        }
        return null;
    }

    private boolean isEventCreator(User user, EventOccurrence occurrence) {
        return occurrence != null
                && occurrence.getEvent() != null
                && occurrence.getEvent().getCreator() != null
                && occurrence.getEvent().getCreator().getId().equals(user.getId());
    }

    private User getVerifiedActiveUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new SecurityException("User account is inactive.");
        }
        if (user.getEmailVerifiedAt() == null) {
            throw new SecurityException("Email must be verified before registering.");
        }
        return user;
    }

    private LocalDateTime utcNow() {
        return LocalDateTime.now(clock.withZone(ZoneOffset.UTC));
    }
}