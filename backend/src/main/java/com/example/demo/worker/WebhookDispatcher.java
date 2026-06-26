package com.example.demo.worker;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Component
public class WebhookDispatcher {

    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcher.class);

    private final HttpClient httpClient;

    public WebhookDispatcher(
            @Value("${app.webhook.connect-timeout-ms}") long connectTimeoutMs,
            @Value("${app.webhook.read-timeout-ms}") long readTimeoutMs) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
    }

    @CircuitBreaker(name = "webhook", fallbackMethod = "fallback")
    public DispatchResult dispatch(String webhookUrl, Map<String, Object> payload) {
        try {
            String body = toJson(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
            log.info("Webhook 호출 결과 url={} status={}", webhookUrl, response.statusCode());
            return new DispatchResult(success, response.statusCode(), null);
        } catch (Exception e) {
            log.error("Webhook 호출 실패 url={}", webhookUrl, e);
            return new DispatchResult(false, null, e.getMessage());
        }
    }

    public DispatchResult fallback(String webhookUrl, Map<String, Object> payload, Throwable t) {
        log.warn("서킷 브레이커 오픈 - Webhook 호출 차단 url={}", webhookUrl);
        return new DispatchResult(false, null, "Circuit breaker open: " + t.getMessage());
    }

    private String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        map.forEach((k, v) -> sb.append("\"").append(k).append("\":\"").append(v).append("\","));
        if (sb.charAt(sb.length() - 1) == ',') sb.deleteCharAt(sb.length() - 1);
        sb.append("}");
        return sb.toString();
    }

    public record DispatchResult(boolean success, Integer statusCode, String errorMessage) {}
}

