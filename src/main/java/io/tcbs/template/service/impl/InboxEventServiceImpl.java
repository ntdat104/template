package io.tcbs.template.service.impl;

import io.tcbs.template.enums.EventTypeEnum;
import io.tcbs.template.enums.InboxStatus;
import io.tcbs.template.model.InboxEvent;
import io.tcbs.template.processor.InboxProcessor;
import io.tcbs.template.repository.InboxEventRepository;
import io.tcbs.template.service.InboxEventService;
import io.tcbs.template.util.UuidGeneratorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class InboxEventServiceImpl implements InboxEventService {

    private final InboxEventRepository inboxEventRepository;
    private final InboxProcessor inboxProcessor;

    @Override
    public boolean existsByEventKey(String key) {
        return inboxEventRepository.existsByKey(key);
    }

    @Override
    public void create(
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
    ) {
        var event = new InboxEvent();
        event.setCode(UuidGeneratorUtil.randomUUID());
        event.setRequestId(requestId);
        event.setTopic(topic);
        event.setPartition(partition);
        event.setOffset(offset);
        event.setKey(key);
        event.setTimestamp(timestamp);
        event.setEventType(eventType);
        event.setAggregateCode(aggregateCode);
        event.setAggregateType(aggregateType);
        event.setPayload(payload);
        event.setStatus(InboxStatus.PENDING);

        var eventSaved = inboxEventRepository.save(event);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        inboxProcessor.execute(eventSaved);
                    }
                }
            );
        } else {
            inboxProcessor.execute(eventSaved);
        }
    }
}
