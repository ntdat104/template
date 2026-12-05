package io.tcbs.template.service.impl;

import io.tcbs.template.annotation.DistributedLock;
import io.tcbs.template.annotation.LogsActivity;
import io.tcbs.template.constants.LockKey;
import io.tcbs.template.constants.RetryConfig;
import io.tcbs.template.dto.request.CreateProductRequest;
import io.tcbs.template.dto.request.PlaceOrderRequest;
import io.tcbs.template.dto.request.UpdateProductRequest;
import io.tcbs.template.dto.response.ProductResponse;
import io.tcbs.template.enums.ErrorCode;
import io.tcbs.template.exception.BusinessException;
import io.tcbs.template.mapper.ProductMapper;
import io.tcbs.template.model.Product;
import io.tcbs.template.repository.ProductRepository;
import io.tcbs.template.service.ProductService;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Override
    @LogsActivity
    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsByCode(request.getCode())) {
            throw new BusinessException(ErrorCode.PRODUCT_ALREADY_EXISTS, request.getCode());
        }

        var product = new Product();
        product.setCode(request.getCode());
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        try {
            return productMapper.convert(productRepository.saveAndFlush(product));
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ErrorCode.PRODUCT_ALREADY_EXISTS, request.getCode());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getByCode(String code) {
        return productMapper.convert(findByCode(code));
    }

    @Override
    @LogsActivity
    @Transactional
    public ProductResponse update(String code, UpdateProductRequest request) {
        Product product = findByCode(code);
        if (!Objects.equals(product.getVersion(), request.getVersion())) {
            throw new BusinessException(ErrorCode.CONCURRENT_MODIFICATION, code);
        }

        product.setName(request.getName());
        product.setPrice(request.getPrice());
        return productMapper.convert(productRepository.saveAndFlush(product));
    }

    @Override
    @LogsActivity
    @Retryable(
        includes = OptimisticLockingFailureException.class,
        maxRetries = RetryConfig.OptimisticLock.MAX_RETRIES,
        delay = RetryConfig.OptimisticLock.DELAY_MILLIS,
        jitter = RetryConfig.OptimisticLock.JITTER_MILLIS,
        multiplier = RetryConfig.OptimisticLock.MULTIPLIER,
        maxDelay = RetryConfig.OptimisticLock.MAX_DELAY_MILLIS
    )
    @Transactional
    public ProductResponse purchaseWithOptimisticLock(String code, int quantity) {
        return purchase(code, quantity);
    }

    @Override
    @LogsActivity
    @DistributedLock(resource = LockKey.Product.NAME, key = "#code", waitTime = LockKey.Product.WAIT_MILLIS)
    @Transactional
    public ProductResponse purchaseWithDistributedLock(String code, int quantity) {
        return purchase(code, quantity);
    }

    @Override
    @LogsActivity
    @DistributedLock(resource = LockKey.Product.NAME, key = "#request.item.productCode", waitTime = LockKey.Product.WAIT_MILLIS)
    @Transactional
    public ProductResponse placeOrder(PlaceOrderRequest request) {
        return purchase(request.getItem().getProductCode(), request.getItem().getQuantity());
    }

    private ProductResponse purchase(String code, int quantity) {
        Product product = findByCode(code);
        product.decreaseStock(quantity);
        return productMapper.convert(productRepository.saveAndFlush(product));
    }

    private Product findByCode(String code) {
        return productRepository.findByCode(code).orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND, code));
    }
}
