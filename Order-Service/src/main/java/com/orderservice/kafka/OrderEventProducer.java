package com.orderservice.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.util.concurrent.ListenableFuture;
import org.springframework.util.concurrent.ListenableFutureCallback;

@Component
@RequiredArgsConstructor
public class OrderEventProducer {
    private static final Logger log = LoggerFactory.getLogger(OrderEventProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${kafka.topic.orders-created:orders.created}")
    private String ordersCreatedTopic;

    /**
     * Publish a raw JSON string to Kafka using orderId as key (if provided).
     * If key is null, it sends without key.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void publish(String key, String jsonPayload) {
        try {
            log.debug("publish -> topic={} key={} payload={}", ordersCreatedTopic, key, jsonPayload);

            final ListenableFuture<SendResult<String, String>> future;
            if (key != null) {
                future = (ListenableFuture<SendResult<String, String>>) kafkaTemplate.send(ordersCreatedTopic, key, jsonPayload);
            } else {
                future = (ListenableFuture<SendResult<String, String>>) kafkaTemplate.send(ordersCreatedTopic, jsonPayload);
            }

            future.addCallback(new ListenableFutureCallback<SendResult<String, String>>() {
                @Override
                public void onSuccess(SendResult<String, String> result) {
                    RecordMetadata meta = result.getRecordMetadata();
                    if (meta != null) {
                        log.info("Published orders.created key={} partition={} offset={}", key, meta.partition(), meta.offset());
                    } else {
                        log.info("Published orders.created key={} (no metadata)", key);
                    }
                }

                @Override
                public void onFailure(Throwable ex) {
                    log.error("Failed to publish orders.created key={}", key, ex);
                }
            });

        } catch (Exception ex) {
            log.error("publish error", ex);
            throw new RuntimeException(ex);
        }
    }
}
