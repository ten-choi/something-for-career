package com.example.demo.tenant;

import java.time.Instant;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String name,
        String apiKey,
        String webhookUrl,
        int rateLimit,
        Instant createdAt
) {
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getApiKey(),
                tenant.getWebhookUrl(),
                tenant.getRateLimit(),
                tenant.getCreatedAt()
        );
    }
}

