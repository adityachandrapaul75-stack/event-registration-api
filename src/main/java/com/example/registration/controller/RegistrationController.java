package com.example.registration.controller;

import com.example.registration.model.Registration;
import com.example.registration.model.RegistrationStatus;
import com.example.registration.service.RegistrationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    // TEMPORARY TEST HELPER: sets CURRENT_USER_ID in session for curl/manual testing.
    // Remove this endpoint when you are done testing.
    @PostMapping("/dev-login/{userId}")
    public ResponseEntity<String> devLogin(@PathVariable Long userId, HttpSession session) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId must be positive.");
        }
        session.setAttribute("CURRENT_USER_ID", userId);
        return ResponseEntity.ok("Session CURRENT_USER_ID set to " + userId);
    }

    @PostMapping("/occurrences/{occurrenceId}")
    public ResponseEntity<RegistrationResponse> registerForOccurrence(
            @PathVariable Long occurrenceId,
            HttpSession session,
            Principal principal) {
        Long currentUserId = resolveCurrentUserId(session, principal);
        Registration created = registrationService.registerForOccurrence(currentUserId, occurrenceId);
        return ResponseEntity.status(HttpStatus.CREATED).body(RegistrationResponse.from(created));
    }

    @GetMapping("/me")
    public ResponseEntity<List<RegistrationResponse>> getMyRegistrations(
            HttpSession session,
            Principal principal) {
        Long currentUserId = resolveCurrentUserId(session, principal);
        List<RegistrationResponse> list = registrationService.getRegistrationsForUser(currentUserId)
                .stream()
                .map(RegistrationResponse::from)
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/{registrationId}/confirm")
    public ResponseEntity<RegistrationResponse> confirmRegistration(
            @PathVariable Long registrationId,
            HttpSession session,
            Principal principal) {
        Long actorUserId = resolveCurrentUserId(session, principal);
        Registration updated = registrationService.confirmRegistration(actorUserId, registrationId);
        return ResponseEntity.ok(RegistrationResponse.from(updated));
    }

    @PostMapping("/{registrationId}/cancel")
    public ResponseEntity<RegistrationResponse> cancelRegistration(
            @PathVariable Long registrationId,
            @RequestBody(required = false) CancelRequest request,
            HttpSession session,
            Principal principal) {
        Long actorUserId = resolveCurrentUserId(session, principal);
        String reason = request != null ? request.getReason() : null;
        Registration updated = registrationService.cancelRegistration(actorUserId, registrationId, reason);
        return ResponseEntity.ok(RegistrationResponse.from(updated));
    }

    @PatchMapping("/{registrationId}/status")
    public ResponseEntity<RegistrationResponse> updateStatus(
            @PathVariable Long registrationId,
            @RequestBody StatusUpdateRequest request,
            HttpSession session,
            Principal principal) {
        Long actorUserId = resolveCurrentUserId(session, principal);
        if (request == null || request.getStatus() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required.");
        }
        Registration updated = switch (request.getStatus()) {
            case CONFIRMED -> registrationService.confirmRegistration(actorUserId, registrationId);
            case CANCELLED -> registrationService.cancelRegistration(actorUserId, registrationId, request.getReason());
            case EXPIRED, PENDING -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direct transition to " + request.getStatus() + " is not supported via this endpoint."
            );
        };
        return ResponseEntity.ok(RegistrationResponse.from(updated));
    }

    @PostMapping("/expire-overdue")
    public ResponseEntity<Integer> expireOverdueRegistrations() {
        return ResponseEntity.ok(registrationService.expireOverdueRegistrations());
    }

    private Long resolveCurrentUserId(HttpSession session, Principal principal) {
        Object attr = session != null ? session.getAttribute("CURRENT_USER_ID") : null;
        if (attr instanceof Long id) {
            return id;
        }
        if (attr instanceof Integer intId) {
            return intId.longValue();
        }
        if (attr instanceof String str && !str.isBlank()) {
            try {
                return Long.parseLong(str);
            } catch (NumberFormatException ignored) {
            }
        }
        if (principal != null && principal.getName() != null) {
            try {
                return Long.parseLong(principal.getName());
            } catch (NumberFormatException ignored) {
            }
        }
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated session is required."
        );
    }

    public static class CancelRequest {
        private String reason;

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public static class StatusUpdateRequest {
        private RegistrationStatus status;
        private String reason;

        public RegistrationStatus getStatus() {
            return status;
        }

        public void setStatus(RegistrationStatus status) {
            this.status = status;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public record RegistrationResponse(
            Long registrationId,
            Long userId,
            Long occurrenceId,
            RegistrationStatus status,
            LocalDateTime registeredAt,
            LocalDateTime expiresAt,
            LocalDateTime confirmedAt,
            Long confirmedByUserId,
            LocalDateTime cancelledAt,
            Long cancelledByUserId,
            String cancellationReason
    ) {
        public static RegistrationResponse from(Registration r) {
            return new RegistrationResponse(
                    r.getId(),
                    r.getUser() != null ? r.getUser().getId() : null,
                    r.getOccurrence() != null ? r.getOccurrence().getId() : null,
                    r.getStatus(),
                    r.getRegisteredAt(),
                    r.getExpiresAt(),
                    r.getConfirmedAt(),
                    r.getConfirmedBy() != null ? r.getConfirmedBy().getId() : null,
                    r.getCancelledAt(),
                    r.getCancelledBy() != null ? r.getCancelledBy().getId() : null,
                    r.getCancellationReason()
            );
        }
    }
}