package io.tcbs.template.messaging.consumer;

import io.tcbs.template.constants.RequestKey;
import io.tcbs.template.constants.Topic;
import io.tcbs.template.enums.EventTypeEnum;
import io.tcbs.template.service.InboxEventService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InboxEventConsumer {

    private final InboxEventService inboxEventService;

    @KafkaListener(topics = Topic.TEMPLATE_EVENTS, containerFactory = "kafkaListenerContainerFactory")
    public void onEvent(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String requestId = getHeader(record, "requestId");
        MDC.put(RequestKey.X_REQUEST_ID, requestId != null ? requestId : "N/A");

        try {
            log.info("Received event | {}", buildLogMetadata(record));
            log.info("Payload: {}", record.value());

            if (inboxEventService.existsByEventKey(record.key())) {
                log.info("Event key: {} is exist", record.key());
                ack.acknowledge();
                return;
            }

            inboxEventService.create(
                requestId,
                record.topic(),
                record.partition(),
                record.offset(),
                record.key(),
                record.timestamp(),
                EventTypeEnum.fromString(getHeader(record, "eventType")),
                getHeader(record, "aggregateCode"),
                getHeader(record, "aggregateType"),
                record.value()
            );
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process event | {}", buildLogMetadata(record), e);
            throw e; // Bắn lỗi lên để Spring Kafka Handler / DLQ xử lý
        } finally {
            MDC.clear(); // Giải phóng thread local
        }
    }

    private String buildLogMetadata(ConsumerRecord<String, String> record) {
        return String.format(
            "topic=%s | partition=%d | offset=%d | key=%s | timestamp=%d | requestId=%s | eventType=%s | aggregateCode=%s | aggregateType=%s",
            record.topic(),
            record.partition(),
            record.offset(),
            record.key(),
            record.timestamp(),
            getHeader(record, "requestId"),
            getHeader(record, "eventType"),
            getHeader(record, "aggregateCode"),
            getHeader(record, "aggregateType")
        );
    }

    private String getHeader(ConsumerRecord<String, String> record, String key) {
        Header h = record.headers().lastHeader(key);
        return h != null ? new String(h.value(), StandardCharsets.UTF_8) : null;
    }
}
