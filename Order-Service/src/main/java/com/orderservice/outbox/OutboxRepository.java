package com.orderservice.outbox;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<Outbox, Long> {
    List<Outbox> findTop100ByPublishedFalseOrderByCreatedAtAsc();
}