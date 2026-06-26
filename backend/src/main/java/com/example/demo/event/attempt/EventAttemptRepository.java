package com.example.demo.event.attempt;

import com.example.demo.event.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventAttemptRepository extends JpaRepository<EventAttempt, UUID> {
    List<EventAttempt> findByEventOrderByAttemptNoAsc(Event event);
}

