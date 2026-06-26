package com.example.demo.worker;

import com.example.demo.common.exception.BusinessException;
import com.example.demo.event.Event;
import com.example.demo.event.EventMessage;
import com.example.demo.event.EventRepository;
import com.example.demo.event.EventStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EventConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);

    private final EventRepository eventRepository;
    private final WebhookDispatcher webhookDispatcher;
    private final RetryHandler retryHandler;

    public EventConsumer(EventRepository eventRepository,
                         WebhookDispatcher webhookDispatcher,
                         RetryHandler retryHandler) {
        this.eventRepository = eventRepository;
        this.webhookDispatcher = webhookDispatcher;
        this.retryHandler = retryHandler;
    }

    @KafkaListener(topics = "${app.kafka.topic.events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(EventMessage message) {
        UUID eventId = message.eventId();
        log.info("이벤트 수신 eventId={}", eventId);

        Event event = eventRepository.findById(eventId)
                .orElseGet(() -> {
                    log.warn("이벤트 없음 (이미 처리됨?) eventId={}", eventId);
                    return null;
                });

        if (event == null || event.getStatus() == EventStatus.DELIVERED || event.getStatus() == EventStatus.DLQ) {
            return;
        }

        event.updateStatus(EventStatus.PROCESSING);
        eventRepository.save(event);

        WebhookDispatcher.DispatchResult result = webhookDispatcher.dispatch(
                message.webhookUrl(), message.payload());

        if (result.success()) {
            retryHandler.handleSuccess(event, result.statusCode());
        } else {
            retryHandler.handleFailure(event, message, result.statusCode(), result.errorMessage());
        }
    }
}

