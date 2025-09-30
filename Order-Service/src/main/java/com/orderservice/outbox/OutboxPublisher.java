package com.orderservice.outbox;


import com.orderservice.kafka.OrderEventProducer;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outboxRepository;
    private final OrderEventProducer producer;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedDelayString = "${outbox.publish.delay:5000}")
    @Transactional
    public void publishPending() {
        List<Outbox> list = outboxRepository.findTop100ByPublishedFalseOrderByCreatedAtAsc();
        if (list.isEmpty()) {
            return;
        }
        log.debug("publishPending - found {} outbox rows", list.size());
        for (Outbox o : list) {
            try {
                // publish using orderId as key if payload contains orderId (optional)
                String key = null;
                try {
                    // try to extract orderId from payload JSON
                    var node = objectMapper.readTree(o.getPayload());
                    if (node.has("orderId")) {
                        key = node.get("orderId").asText();
                    }
                } catch (Exception ignore) {}

                producer.publish(key, o.getPayload());
                // mark published
                o.setPublished(true);
                outboxRepository.save(o);
                log.info("publishPending - published outbox id={} topic={}", o.getId(), o.getTopic());
            } catch (Exception ex) {
                log.warn("publishPending - failed publishing outbox id={} err={}", o.getId(), ex.toString());
                // don't set published; next run will retry
            }
        }
    }
}
