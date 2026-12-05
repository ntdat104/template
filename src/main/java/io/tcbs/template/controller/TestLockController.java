package io.tcbs.template.controller;

import io.tcbs.template.annotation.LogsActivity;
import io.tcbs.template.constants.UrlExternal;
import io.tcbs.template.dto.request.CreateProductRequest;
import io.tcbs.template.dto.request.PlaceOrderRequest;
import io.tcbs.template.dto.request.PurchaseProductRequest;
import io.tcbs.template.dto.request.UpdateProductRequest;
import io.tcbs.template.dto.response.BaseResponse;
import io.tcbs.template.enums.LockStrategy;
import io.tcbs.template.enums.LogType;
import io.tcbs.template.exception.BusinessException;
import io.tcbs.template.service.ProductService;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TestLockController {

    private static final String SUCCESS = "SUCCESS";

    private final ProductService productService;

    @LogsActivity(type = LogType.HTTP)
    @PostMapping(UrlExternal.TEST_LOCK_PRODUCT_PATH)
    public BaseResponse<?> create(@Valid @RequestBody CreateProductRequest request) {
        return BaseResponse.success(productService.create(request));
    }

    @LogsActivity(type = LogType.HTTP)
    @GetMapping(UrlExternal.TEST_LOCK_PRODUCT_DETAIL_PATH)
    public BaseResponse<?> get(@PathVariable("code") String code) {
        return BaseResponse.success(productService.getByCode(code));
    }

    @LogsActivity(type = LogType.HTTP)
    @PutMapping(UrlExternal.TEST_LOCK_PRODUCT_DETAIL_PATH)
    public BaseResponse<?> update(@PathVariable("code") String code, @Valid @RequestBody UpdateProductRequest request) {
        return BaseResponse.success(productService.update(code, request));
    }

    @LogsActivity(type = LogType.HTTP)
    @PostMapping(UrlExternal.TEST_LOCK_OPTIMISTIC_PURCHASE_PATH)
    public BaseResponse<?> purchaseOptimistic(@PathVariable("code") String code, @Valid @RequestBody PurchaseProductRequest request) {
        return BaseResponse.success(productService.purchaseWithOptimisticLock(code, request.getQuantity()));
    }

    @LogsActivity(type = LogType.HTTP)
    @PostMapping(UrlExternal.TEST_LOCK_DISTRIBUTED_PURCHASE_PATH)
    public BaseResponse<?> purchaseDistributed(@PathVariable("code") String code, @Valid @RequestBody PurchaseProductRequest request) {
        return BaseResponse.success(productService.purchaseWithDistributedLock(code, request.getQuantity()));
    }

    @LogsActivity(type = LogType.HTTP)
    @PostMapping(UrlExternal.TEST_LOCK_ORDER_PATH)
    public BaseResponse<?> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return BaseResponse.success(productService.placeOrder(request));
    }

    @LogsActivity(type = LogType.HTTP)
    @PostMapping(UrlExternal.TEST_LOCK_PURCHASE_BURST_PATH)
    public BaseResponse<?> purchaseBurst(
        @PathVariable("code") String code,
        @RequestParam(defaultValue = "OPTIMISTIC") LockStrategy strategy,
        @RequestParam(defaultValue = "20") int concurrency,
        @RequestParam(defaultValue = "1") int quantity
    ) {
        int stockBefore = productService.getByCode(code).getStock();
        long start = System.currentTimeMillis();

        List<String> outcomes = new ArrayList<>(concurrency);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<String>> futures = new ArrayList<>(concurrency);
            for (int i = 0; i < concurrency; i++) {
                futures.add(CompletableFuture.supplyAsync(() -> purchase(strategy, code, quantity), executor));
            }
            futures.forEach(future -> outcomes.add(future.join()));
        }

        Map<String, Long> summary = outcomes
            .stream()
            .collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting()));
        long succeeded = summary.getOrDefault(SUCCESS, 0L);
        int stockAfter = productService.getByCode(code).getStock();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("strategy", strategy);
        result.put("concurrency", concurrency);
        result.put("quantity", quantity);
        result.put("stockBefore", stockBefore);
        result.put("stockAfter", stockAfter);
        result.put("succeeded", succeeded);
        result.put("consistent", stockBefore - stockAfter == succeeded * quantity);
        result.put("outcomes", summary);
        result.put("totalMillis", System.currentTimeMillis() - start);
        return BaseResponse.success(result);
    }

    private String purchase(LockStrategy strategy, String code, int quantity) {
        try {
            switch (strategy) {
                case OPTIMISTIC -> productService.purchaseWithOptimisticLock(code, quantity);
                case DISTRIBUTED -> productService.purchaseWithDistributedLock(code, quantity);
            }
            return SUCCESS;
        } catch (BusinessException ex) {
            return ex.getErrorCode().name();
        } catch (Exception ex) {
            return ex.getClass().getSimpleName();
        }
    }
}
