package io.tcbs.template.service;

import io.tcbs.template.dto.request.CreateProductRequest;
import io.tcbs.template.dto.request.PlaceOrderRequest;
import io.tcbs.template.dto.request.UpdateProductRequest;
import io.tcbs.template.dto.response.ProductResponse;

public interface ProductService {
    ProductResponse create(CreateProductRequest request);

    ProductResponse getByCode(String code);

    ProductResponse update(String code, UpdateProductRequest request);

    ProductResponse purchaseWithOptimisticLock(String code, int quantity);

    ProductResponse purchaseWithDistributedLock(String code, int quantity);

    ProductResponse placeOrder(PlaceOrderRequest request);
}
