package com.example.registration.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @Column(name = "organization_id")
    private Long organizationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "contact_email", length = 255)
    private String contactEmail;

    @Column(name = "recurrence_type", length = 10)
    private String recurrenceType;

    @Column(name = "first_start_at")
    private LocalDateTime firstStartAt;

    @Column(name = "first_end_at")
    private LocalDateTime firstEndAt;

    @Column(name = "recurrence_end_date")
    private LocalDate recurrenceEndDate;

    @Column(name = "registration_required")
    private Boolean registrationRequired;

    @Column(name = "default_capacity")
    private Integer defaultCapacity;

    @Column(name = "registration_close_hours_before")
    private Integer registrationCloseHoursBefore = 0;

    @Column(name = "cancellation_close_hours_before")
    private Integer cancellationCloseHoursBefore = 0;

    @Column(name = "is_paid")
    private Boolean isPaid;

    @Column(name = "price", precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "payment_url", length = 500)
    private String paymentUrl;

    @Column(name = "payment_deadline_hours")
    private Integer paymentDeadlineHours = 24;

    @Column(name = "status", nullable = false, length = 10)
    private String status = "DRAFT";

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

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @OneToMany(mappedBy = "event")
    private List<EventOccurrence> occurrences;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(Clock.systemUTC().withZone(ZoneOffset.UTC));
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (registrationCloseHoursBefore == null) {
            registrationCloseHoursBefore = 0;
        }
        if (cancellationCloseHoursBefore == null) {
            cancellationCloseHoursBefore = 0;
        }
        if (paymentDeadlineHours == null) {
            paymentDeadlineHours = 24;
        }
        if (status == null) {
            status = "DRAFT";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now(Clock.systemUTC().withZone(ZoneOffset.UTC));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getCreator() { return creator; }
    public void setCreator(User creator) { this.creator = creator; }

    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }

    public Venue getVenue() { return venue; }
    public void setVenue(Venue venue) { this.venue = venue; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getRecurrenceType() { return recurrenceType; }
    public void setRecurrenceType(String recurrenceType) { this.recurrenceType = recurrenceType; }

    public LocalDateTime getFirstStartAt() { return firstStartAt; }
    public void setFirstStartAt(LocalDateTime firstStartAt) { this.firstStartAt = firstStartAt; }

    public LocalDateTime getFirstEndAt() { return firstEndAt; }
    public void setFirstEndAt(LocalDateTime firstEndAt) { this.firstEndAt = firstEndAt; }

    public LocalDate getRecurrenceEndDate() { return recurrenceEndDate; }
    public void setRecurrenceEndDate(LocalDate recurrenceEndDate) { this.recurrenceEndDate = recurrenceEndDate; }

    public Boolean getRegistrationRequired() { return registrationRequired; }
    public void setRegistrationRequired(Boolean registrationRequired) { this.registrationRequired = registrationRequired; }

    public Integer getDefaultCapacity() { return defaultCapacity; }
    public void setDefaultCapacity(Integer defaultCapacity) { this.defaultCapacity = defaultCapacity; }

    public Integer getRegistrationCloseHoursBefore() { return registrationCloseHoursBefore; }
    public void setRegistrationCloseHoursBefore(Integer registrationCloseHoursBefore) { this.registrationCloseHoursBefore = registrationCloseHoursBefore; }

    public Integer getCancellationCloseHoursBefore() { return cancellationCloseHoursBefore; }
    public void setCancellationCloseHoursBefore(Integer cancellationCloseHoursBefore) { this.cancellationCloseHoursBefore = cancellationCloseHoursBefore; }

    public Boolean getIsPaid() { return isPaid; }
    public void setIsPaid(Boolean isPaid) { this.isPaid = isPaid; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getPaymentUrl() { return paymentUrl; }
    public void setPaymentUrl(String paymentUrl) { this.paymentUrl = paymentUrl; }

    public Integer getPaymentDeadlineHours() { return paymentDeadlineHours; }
    public void setPaymentDeadlineHours(Integer paymentDeadlineHours) { this.paymentDeadlineHours = paymentDeadlineHours; }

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

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }

    public List<EventOccurrence> getOccurrences() { return occurrences; }
    public void setOccurrences(List<EventOccurrence> occurrences) { this.occurrences = occurrences; }
}