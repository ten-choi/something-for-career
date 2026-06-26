package com.example.demo.event;

import java.util.Map;
import java.util.UUID;

public record EventMessage(
        UUID eventId,
        UUID tenantId,
        String webhookUrl,
        Map<String, Object> payload,
        int attemptCount
) {
    public static EventMessage from(Event event) {
        return new EventMessage(
                event.getId(),
                event.getTenant().getId(),
                event.getTenant().getWebhookUrl(),
                event.getPayload(),
                event.getAttemptCount()
        );
    }
}

