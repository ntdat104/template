package io.tcbs.template.service;

import io.tcbs.template.enums.EventTypeEnum;

public interface InboxEventService {
    boolean existsByEventKey(String key);

    void create(
        String requestId,
        String topic,
        Integer partition,
        Long offset,
        String key,
        Long timestamp,
        EventTypeEnum eventType,
        String aggregateCode,
        String aggregateType,
        String payload
    );
}
