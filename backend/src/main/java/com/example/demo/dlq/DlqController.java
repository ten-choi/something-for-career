package com.example.demo.dlq;

import com.example.demo.event.EventResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dlq")
public class DlqController {

    private final DlqService dlqService;

    public DlqController(DlqService dlqService) {
        this.dlqService = dlqService;
    }

    @GetMapping
    public ResponseEntity<Page<EventResponse>> listDlq(
            @RequestParam UUID tenantId,
            Pageable pageable) {
        return ResponseEntity.ok(dlqService.listDlq(tenantId, pageable));
    }

    @PostMapping("/{eventId}/replay")
    public ResponseEntity<EventResponse> replay(@PathVariable UUID eventId) {
        return ResponseEntity.ok(dlqService.replay(eventId));
    }
}

