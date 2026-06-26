package com.example.demo.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EventProducer {

    private static final Logger log = LoggerFactory.getLogger(EventProducer.class);

    private final KafkaTemplate<String, EventMessage> kafkaTemplate;

    @Value("${app.kafka.topic.events}")
    private String eventsTopic;

    public EventProducer(KafkaTemplate<String, EventMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(Event event) {
        String key = event.getTenant().getId().toString();
        EventMessage message = EventMessage.from(event);
        kafkaTemplate.send(eventsTopic, key, message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("이벤트 발행 실패 eventId={}", event.getId(), ex);
                    } else {
                        log.info("이벤트 발행 완료 eventId={} topic={}", event.getId(), eventsTopic);
                    }
                });
    }
}

