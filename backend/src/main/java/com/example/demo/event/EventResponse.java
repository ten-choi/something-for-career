package com.example.demo.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record EventResponse(
        UUID id,
        UUID tenantId,
        Map<String, Object> payload,
        EventStatus status,
        int attemptCount,
        String idempotencyKey,
        Instant createdAt,
        Instant updatedAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTenant().getId(),
                event.getPayload(),
                event.getStatus(),
                event.getAttemptCount(),
                event.getIdempotencyKey(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}

