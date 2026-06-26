package com.example.demo.event;

import java.util.Map;

public record EventRequest(
        Map<String, Object> payload,
        String idempotencyKey
) {}

