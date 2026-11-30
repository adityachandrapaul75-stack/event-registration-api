package com.example.registration.model;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "event_occurrences")
public class EventOccurrence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "occurrence_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "start_datetime", nullable = false)
    private LocalDateTime startDatetime;

    @Column(name = "end_datetime", nullable = false)
    private LocalDateTime endDatetime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id")
    private Venue venueOverride;

    @Column(name = "capacity_override")
    private Integer capacityOverride;

    @Column(name = "registration_close_at_override")
    private LocalDateTime registrationCloseAtOverride;

    @Column(name = "cancellation_close_at_override")
    private LocalDateTime cancellationCloseAtOverride;

    @Column(name = "status", nullable = false, length = 10)
    private String status = "SCHEDULED";

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by_user_id")
    private User cancelledBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(Clock.systemUTC().withZone(ZoneOffset.UTC));
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (status == null) {
            status = "SCHEDULED";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now(Clock.systemUTC().withZone(ZoneOffset.UTC));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }

    public LocalDateTime getStartDatetime() { return startDatetime; }
    public void setStartDatetime(LocalDateTime startDatetime) { this.startDatetime = startDatetime; }

    public LocalDateTime getEndDatetime() { return endDatetime; }
    public void setEndDatetime(LocalDateTime endDatetime) { this.endDatetime = endDatetime; }

    public Venue getVenueOverride() { return venueOverride; }
    public void setVenueOverride(Venue venueOverride) { this.venueOverride = venueOverride; }

    public Integer getCapacityOverride() { return capacityOverride; }
    public void setCapacityOverride(Integer capacityOverride) { this.capacityOverride = capacityOverride; }

    public LocalDateTime getRegistrationCloseAtOverride() { return registrationCloseAtOverride; }
    public void setRegistrationCloseAtOverride(LocalDateTime registrationCloseAtOverride) { this.registrationCloseAtOverride = registrationCloseAtOverride; }

    public LocalDateTime getCancellationCloseAtOverride() { return cancellationCloseAtOverride; }
    public void setCancellationCloseAtOverride(LocalDateTime cancellationCloseAtOverride) { this.cancellationCloseAtOverride = cancellationCloseAtOverride; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public User getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(User cancelledBy) { this.cancelledBy = cancelledBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}