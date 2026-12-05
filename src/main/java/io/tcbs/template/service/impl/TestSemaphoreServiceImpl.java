package io.tcbs.template.service.impl;

import io.tcbs.template.concurrency.DistributedSemaphoreTemplate;
import io.tcbs.template.concurrency.SemaphoreTemplate;
import io.tcbs.template.service.TestSemaphoreService;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TestSemaphoreServiceImpl implements TestSemaphoreService {

    private final SemaphoreTemplate semaphoreTemplate;
    private final DistributedSemaphoreTemplate distributedSemaphoreTemplate;

    @Override
    public String processOrder(String orderId) {
        return semaphoreTemplate.execute(() -> {
            Thread.sleep(2000);
            return "Đã xử lý xong đơn hàng: " + orderId;
        });
    }

    @Override
    public String processOrderWithFallback(String orderId) {
        return semaphoreTemplate.executeWithTimeout(
            500,
            TimeUnit.MILLISECONDS,

            () -> {
                Thread.sleep(1000);
                return "Xử lý thành công cho đơn: " + orderId;
            },

            () -> "Hệ thống quá tải, không thể xử lý đơn " + orderId + " lúc này!"
        );
    }

    @Override
    public void sendNotification(String userId) {
        semaphoreTemplate.executeVoid(() -> {
            System.out.println("Đã gửi thông báo cho: " + userId);
        });
    }

    @Override
    public String placeOrder(String orderId) {
        return distributedSemaphoreTemplate.execute(
            "semaphore:trade-order-limit",
            10,
            2,
            TimeUnit.SECONDS,

            () -> {
                return "Đặt lệnh thành công cho order: " + orderId;
            },

            () -> "Hệ thống giao dịch đang quá tải. Vui lòng thử lại sau!"
        );
    }

    @Override
    public String placeOrderBlocking(String orderId) {
        return distributedSemaphoreTemplate.execute(
            "semaphore:trade-order-blocking",
            5,

            () -> {
                Thread.sleep(1000);
                return "Đặt lệnh (blocking) thành công cho order: " + orderId;
            }
        );
    }
}
