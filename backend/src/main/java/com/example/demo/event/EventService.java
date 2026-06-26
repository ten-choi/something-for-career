package com.example.demo.event;

import com.example.demo.common.exception.BusinessException;
import com.example.demo.tenant.Tenant;
import com.example.demo.tenant.TenantService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final TenantService tenantService;
    private final EventProducer eventProducer;

    public EventService(EventRepository eventRepository,
                        TenantService tenantService,
                        EventProducer eventProducer) {
        this.eventRepository = eventRepository;
        this.tenantService = tenantService;
        this.eventProducer = eventProducer;
    }

    @Transactional
    public EventResponse submit(String apiKey, EventRequest request) {
        Tenant tenant = tenantService.getByApiKey(apiKey);

        // 멱등성 검사
        if (request.idempotencyKey() != null) {
            eventRepository.findByIdempotencyKey(request.idempotencyKey())
                    .ifPresent(existing -> {
                        throw BusinessException.conflict(
                                "이미 처리된 요청입니다. idempotencyKey=" + request.idempotencyKey());
                    });
        }

        Event event = new Event(tenant, request.payload(), request.idempotencyKey());
        eventRepository.save(event);
        eventProducer.publish(event);
        return EventResponse.from(event);
    }

    public EventResponse getById(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> BusinessException.notFound("이벤트를 찾을 수 없습니다: " + eventId));
        return EventResponse.from(event);
    }

    public Page<EventResponse> list(UUID tenantId, EventStatus status, Pageable pageable) {
        Page<Event> page = (status != null)
                ? eventRepository.findByTenantIdAndStatus(tenantId, status, pageable)
                : eventRepository.findByTenantId(tenantId, pageable);
        return page.map(EventResponse::from);
    }
}

