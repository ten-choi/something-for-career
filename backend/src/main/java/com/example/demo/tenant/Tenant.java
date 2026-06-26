package com.example.demo.tenant;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "api_key", nullable = false, unique = true)
    private String apiKey;

    @Column(name = "webhook_url", nullable = false, length = 1000)
    private String webhookUrl;

    @Column(name = "rate_limit", nullable = false)
    private int rateLimit = 100;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Tenant() {}

    public Tenant(String name, String apiKey, String webhookUrl, int rateLimit) {
        this.name = name;
        this.apiKey = apiKey;
        this.webhookUrl = webhookUrl;
        this.rateLimit = rateLimit;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getApiKey() { return apiKey; }
    public String getWebhookUrl() { return webhookUrl; }
    public int getRateLimit() { return rateLimit; }
    public Instant getCreatedAt() { return createdAt; }
}

