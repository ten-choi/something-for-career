package com.example.demo.dlq;

import com.example.demo.event.Event;
import com.example.demo.event.EventMessage;
import com.example.demo.event.EventRepository;
import com.example.demo.event.EventStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DlqConsumer {

    private static final Logger log = LoggerFactory.getLogger(DlqConsumer.class);

    private final EventRepository eventRepository;

    public DlqConsumer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @KafkaListener(topics = "${app.kafka.topic.dlq}", groupId = "${spring.kafka.consumer.group-id}-dlq")
    public void consume(EventMessage message) {
        log.warn("DLQ 이벤트 수신 eventId={}", message.eventId());
        eventRepository.findById(message.eventId()).ifPresent(event -> {
            if (event.getStatus() != EventStatus.DLQ) {
                event.updateStatus(EventStatus.DLQ);
                eventRepository.save(event);
            }
        });
    }
}

