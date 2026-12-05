package io.tcbs.template.processor;

import io.tcbs.template.enums.InboxStatus;
import io.tcbs.template.model.InboxEvent;
import io.tcbs.template.repository.InboxEventRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InboxProcessor {

    private final InboxEventRepository inboxEventRepository;

    @Async
    public void execute(InboxEvent inboxEvent) {
        String code = inboxEvent.getCode();

        try {
            inboxEventRepository.markStatus(code, InboxStatus.PROCESSING);

            Thread.sleep(3000);

            inboxEventRepository.markStatus(code, InboxStatus.SUCCESS, Instant.now());
            log.info("Xử lý InboxEvent thành công cho code: {}", code);
        } catch (InterruptedException e) {
            log.error("Tiến trình bị gián đoạn cho code: {}", code, e);
            Thread.currentThread().interrupt();
            inboxEventRepository.markStatus(code, InboxStatus.FAILED);
        } catch (Exception e) {
            log.error("Xử lý InboxEvent thất bại cho code: {}", code, e);
            inboxEventRepository.markStatus(code, InboxStatus.FAILED);
        }
    }
}
