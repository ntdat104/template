package io.tcbs.template.service.impl;

import io.tcbs.template.service.TestAsyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TestAsyncServiceImpl implements TestAsyncService {

    @Async
    @Override
    public void processAsyncTask() {
        log.info("Running on: {}", Thread.currentThread());
    }

    @Async("platformThreadExecutor")
    @Override
    public void processCpuIntensiveTask() {
        log.info("Running on: {}", Thread.currentThread());
    }
}
