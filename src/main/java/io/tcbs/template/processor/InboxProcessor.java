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
            // 1. Đánh dấu trạng thái đang xử lý
            inboxEventRepository.markStatus(code, InboxStatus.PROCESSING);

            // 2. Tạm dừng (ví dụ: sleep 3 giây)
            Thread.sleep(3000);

            // 3. Đánh dấu xử lý thành công
            inboxEventRepository.markStatus(code, InboxStatus.SUCCESS, Instant.now());
            log.info("Xử lý InboxEvent thành công cho code: {}", code);
        } catch (InterruptedException e) {
            log.error("Tiến trình bị gián đoạn cho code: {}", code, e);
            Thread.currentThread().interrupt(); // Restore interrupted status
            inboxEventRepository.markStatus(code, InboxStatus.FAILED);
        } catch (Exception e) {
            log.error("Xử lý InboxEvent thất bại cho code: {}", code, e);
            inboxEventRepository.markStatus(code, InboxStatus.FAILED);
        }
    }
}
