package com.example.demo.event.attempt;

import com.example.demo.event.Event;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "event_attempts")
public class EventAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "attempt_no", nullable = false)
    private int attemptNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status;

    @Column(name = "response_code")
    private Integer responseCode;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt = Instant.now();

    protected EventAttempt() {}

    public EventAttempt(Event event, int attemptNo, AttemptStatus status,
                        Integer responseCode, String errorMessage) {
        this.event = event;
        this.attemptNo = attemptNo;
        this.status = status;
        this.responseCode = responseCode;
        this.errorMessage = errorMessage;
    }

    public UUID getId() { return id; }
    public Event getEvent() { return event; }
    public int getAttemptNo() { return attemptNo; }
    public AttemptStatus getStatus() { return status; }
    public Integer getResponseCode() { return responseCode; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getAttemptedAt() { return attemptedAt; }
}

