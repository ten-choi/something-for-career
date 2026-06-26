package com.example.demo.event;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {
    Optional<Event> findByIdempotencyKey(String idempotencyKey);
    Page<Event> findByTenantIdAndStatus(UUID tenantId, EventStatus status, Pageable pageable);
    Page<Event> findByTenantId(UUID tenantId, Pageable pageable);
}

