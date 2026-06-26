package com.example.demo.tenant;

import java.util.UUID;

public record TenantRequest(
        String name,
        String webhookUrl,
        Integer rateLimit
) {}

