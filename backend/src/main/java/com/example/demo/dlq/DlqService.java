package com.example.demo.dlq;

import com.example.demo.common.exception.BusinessException;
import com.example.demo.event.Event;
import com.example.demo.event.EventMessage;
import com.example.demo.event.EventRepository;
import com.example.demo.event.EventResponse;
import com.example.demo.event.EventStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DlqService {

    private final EventRepository eventRepository;
    private final KafkaTemplate<String, EventMessage> kafkaTemplate;

    @Value("${app.kafka.topic.events}")
    private String eventsTopic;

    public DlqService(EventRepository eventRepository,
                      KafkaTemplate<String, EventMessage> kafkaTemplate) {
        this.eventRepository = eventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    public Page<EventResponse> listDlq(UUID tenantId, Pageable pageable) {
        return eventRepository.findByTenantIdAndStatus(tenantId, EventStatus.DLQ, pageable)
                .map(EventResponse::from);
    }

    @Transactional
    public EventResponse replay(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> BusinessException.notFound("이벤트를 찾을 수 없습니다: " + eventId));

        if (event.getStatus() != EventStatus.DLQ) {
            throw BusinessException.badRequest("DLQ 상태의 이벤트만 재처리할 수 있습니다.");
        }

        event.updateStatus(EventStatus.PENDING);
        eventRepository.save(event);

        EventMessage message = EventMessage.from(event);
        kafkaTemplate.send(eventsTopic, event.getTenant().getId().toString(), message);
        return EventResponse.from(event);
    }
}

