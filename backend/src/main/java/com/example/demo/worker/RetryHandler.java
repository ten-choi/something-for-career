package com.example.demo.worker;

import com.example.demo.event.Event;
import com.example.demo.event.EventMessage;
import com.example.demo.event.EventRepository;
import com.example.demo.event.EventStatus;
import com.example.demo.event.attempt.AttemptStatus;
import com.example.demo.event.attempt.EventAttempt;
import com.example.demo.event.attempt.EventAttemptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RetryHandler {

    private static final Logger log = LoggerFactory.getLogger(RetryHandler.class);

    private final EventRepository eventRepository;
    private final EventAttemptRepository attemptRepository;
    private final KafkaTemplate<String, EventMessage> kafkaTemplate;

    @Value("${app.webhook.max-attempts}")
    private int maxAttempts;

    @Value("${app.kafka.topic.events}")
    private String eventsTopic;

    @Value("${app.kafka.topic.dlq}")
    private String dlqTopic;

    public RetryHandler(EventRepository eventRepository,
                        EventAttemptRepository attemptRepository,
                        KafkaTemplate<String, EventMessage> kafkaTemplate) {
        this.eventRepository = eventRepository;
        this.attemptRepository = attemptRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public void handleSuccess(Event event, int statusCode) {
        event.incrementAttempt();
        event.updateStatus(EventStatus.DELIVERED);
        eventRepository.save(event);
        attemptRepository.save(new EventAttempt(
                event, event.getAttemptCount(), AttemptStatus.SUCCESS, statusCode, null));
        log.info("이벤트 전달 성공 eventId={}", event.getId());
    }

    @Transactional
    public void handleFailure(Event event, EventMessage message, Integer statusCode, String errorMessage) {
        event.incrementAttempt();
        eventRepository.save(event);
        attemptRepository.save(new EventAttempt(
                event, event.getAttemptCount(), AttemptStatus.FAILURE, statusCode, errorMessage));

        if (event.getAttemptCount() >= maxAttempts) {
            event.updateStatus(EventStatus.DLQ);
            eventRepository.save(event);
            kafkaTemplate.send(dlqTopic, event.getTenant().getId().toString(), message);
            log.warn("이벤트 DLQ 이동 eventId={} attempts={}", event.getId(), event.getAttemptCount());
        } else {
            event.updateStatus(EventStatus.FAILED);
            eventRepository.save(event);
            // 지수 백오프 후 재발행
            long delayMs = (long) Math.pow(2, event.getAttemptCount()) * 1000L;
            scheduleRetry(message, delayMs);
        }
    }

    private void scheduleRetry(EventMessage message, long delayMs) {
        Thread.ofVirtual().start(() -> {
            try {
                Thread.sleep(delayMs);
                kafkaTemplate.send(eventsTopic, message.tenantId().toString(), message);
                log.info("이벤트 재시도 발행 eventId={} delayMs={}", message.eventId(), delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }
}

