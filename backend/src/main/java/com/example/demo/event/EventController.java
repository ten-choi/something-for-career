package com.example.demo.event;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<EventResponse> submit(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody EventRequest request) {
        return ResponseEntity.ok(eventService.submit(apiKey, request));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventResponse> getById(@PathVariable UUID eventId) {
        return ResponseEntity.ok(eventService.getById(eventId));
    }

    @GetMapping
    public ResponseEntity<Page<EventResponse>> list(
            @RequestParam UUID tenantId,
            @RequestParam(required = false) EventStatus status,
            Pageable pageable) {
        return ResponseEntity.ok(eventService.list(tenantId, status, pageable));
    }
}

