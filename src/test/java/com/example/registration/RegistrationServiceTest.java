package com.example.registration;

import com.example.registration.model.Event;
import com.example.registration.model.EventOccurrence;
import com.example.registration.model.Registration;
import com.example.registration.model.RegistrationStatus;
import com.example.registration.model.User;
import com.example.registration.repository.EventOccurrenceRepository;
import com.example.registration.repository.RegistrationRepository;
import com.example.registration.repository.UserRepository;
import com.example.registration.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RegistrationServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-11-28T10:00:00Z");

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventOccurrenceRepository eventOccurrenceRepository;

    private Clock clock;
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        clock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        registrationService = new RegistrationService(
                registrationRepository,
                eventOccurrenceRepository,
                userRepository,
                clock
        );
    }

    private User activeVerifiedUser(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole("USER");
        user.setIsActive(true);
        user.setEmailVerifiedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        return user;
    }

    private EventOccurrence scheduledOccurrence(Long occurrenceId, User creator, Integer capacity, LocalDateTime startAt) {
        Event event = new Event();
        event.setId(10L);
        event.setCreator(creator);
        event.setStatus("PUBLISHED");
        event.setRegistrationRequired(true);
        event.setDefaultCapacity(capacity);
        event.setIsPaid(false);

        EventOccurrence occurrence = new EventOccurrence();
        occurrence.setId(occurrenceId);
        occurrence.setEvent(event);
        occurrence.setStatus("SCHEDULED");
        occurrence.setStartDatetime(startAt);
        return occurrence;
    }

    @Test
    void testRegisterForOccurrence_Success() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User user = activeVerifiedUser(1L, "student1@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 5, LocalDateTime.of(2026, 12, 10, 18, 0)
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(eventOccurrenceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(occurrence));
        when(registrationRepository.existsByUser_IdAndOccurrence_IdAndStatusIn(eq(1L), eq(1L), any()))
                .thenReturn(false);
        when(registrationRepository.countByOccurrence_IdAndStatusIn(eq(1L), any()))
                .thenReturn(0L);
        when(registrationRepository.save(any(Registration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Registration registration = registrationService.registerForOccurrence(1L, 1L);

        assertNotNull(registration);
        assertEquals(RegistrationStatus.CONFIRMED, registration.getStatus());
        assertNotNull(registration.getConfirmedAt());
        assertEquals(user, registration.getUser());
        assertEquals(occurrence, registration.getOccurrence());
    }

    @Test
    void testRegisterForPaidOccurrence_CreatesPendingWithExpiry() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User user = activeVerifiedUser(1L, "student1@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 20, LocalDateTime.of(2026, 12, 10, 18, 0)
        );
        occurrence.getEvent().setIsPaid(true);
        occurrence.getEvent().setPrice(new BigDecimal("2500.00"));
        occurrence.getEvent().setCurrency("HUF");
        occurrence.getEvent().setPaymentDeadlineHours(24);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(eventOccurrenceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(occurrence));
        when(registrationRepository.existsByUser_IdAndOccurrence_IdAndStatusIn(eq(1L), eq(1L), any()))
                .thenReturn(false);
        when(registrationRepository.countByOccurrence_IdAndStatusIn(eq(1L), any()))
                .thenReturn(0L);
        when(registrationRepository.save(any(Registration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Registration registration = registrationService.registerForOccurrence(1L, 1L);

        assertEquals(RegistrationStatus.PENDING, registration.getStatus());
        assertEquals(LocalDateTime.of(2026, 11, 28, 10, 0), registration.getRegisteredAt());
        assertEquals(LocalDateTime.of(2026, 11, 29, 10, 0), registration.getExpiresAt());
    }

    @Test
    void testRegisterForOccurrence_Duplicate() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User user = activeVerifiedUser(1L, "student1@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 5, LocalDateTime.of(2026, 12, 10, 18, 0)
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(eventOccurrenceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(occurrence));
        when(registrationRepository.existsByUser_IdAndOccurrence_IdAndStatusIn(eq(1L), eq(1L), any()))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () ->
                registrationService.registerForOccurrence(1L, 1L));
    }

    @Test
    void testRegisterForOccurrence_OccurrenceFull() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User user = activeVerifiedUser(2L, "student2@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 1, LocalDateTime.of(2026, 12, 10, 18, 0)
        );

        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(eventOccurrenceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(occurrence));
        when(registrationRepository.existsByUser_IdAndOccurrence_IdAndStatusIn(eq(2L), eq(1L), any()))
                .thenReturn(false);
        when(registrationRepository.countByOccurrence_IdAndStatusIn(eq(1L), any()))
                .thenReturn(1L);

        assertThrows(IllegalStateException.class, () ->
                registrationService.registerForOccurrence(2L, 1L));
    }

    @Test
    void testRegisterForOccurrence_UserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerForOccurrence(99L, 1L));
    }

    @Test
    void testConfirmRegistration_ByOrganizerSuccess() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User student = activeVerifiedUser(1L, "student1@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 10, LocalDateTime.of(2026, 12, 10, 18, 0)
        );

        Registration reg = new Registration();
        reg.setId(5L);
        reg.setUser(student);
        reg.setOccurrence(occurrence);
        reg.setStatus(RegistrationStatus.PENDING);
        reg.setExpiresAt(LocalDateTime.of(2026, 11, 29, 10, 0));

        when(userRepository.findById(100L)).thenReturn(Optional.of(organizer));
        when(registrationRepository.findById(5L)).thenReturn(Optional.of(reg));
        when(eventOccurrenceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(occurrence));
        when(registrationRepository.save(any(Registration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Registration confirmed = registrationService.confirmRegistration(100L, 5L);

        assertEquals(RegistrationStatus.CONFIRMED, confirmed.getStatus());
        assertNotNull(confirmed.getConfirmedAt());
        assertEquals(organizer, confirmed.getConfirmedBy());
    }

    @Test
    void testCancelRegistration_Success() {
        User organizer = activeVerifiedUser(100L, "org@pte.hu");
        User user = activeVerifiedUser(1L, "student1@pte.hu");
        EventOccurrence occurrence = scheduledOccurrence(
                1L, organizer, 10, LocalDateTime.of(2026, 12, 10, 18, 0)
        );

        Registration reg = new Registration();
        reg.setId(1L);
        reg.setUser(user);
        reg.setOccurrence(occurrence);
        reg.setStatus(RegistrationStatus.CONFIRMED);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(registrationRepository.findById(1L)).thenReturn(Optional.of(reg));
        when(registrationRepository.save(any(Registration.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Registration cancelled = assertDoesNotThrow(() ->
                registrationService.cancelRegistration(1L, 1L, null));

        assertEquals(RegistrationStatus.CANCELLED, cancelled.getStatus());
        assertNotNull(cancelled.getCancelledAt());
    }
}