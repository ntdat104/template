package io.tcbs.template.mapper;

import io.tcbs.template.dto.response.ProductResponse;
import io.tcbs.template.model.Product;
import io.tcbs.template.util.DatetimeUtil;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper extends AbstractMapper<Product, ProductResponse> {

    @Override
    public ProductResponse convert(Product source, Map<String, Object> parameters) {
        if (source == null) {
            return null;
        }

        var target = new ProductResponse();
        target.setId(source.getId());
        target.setCode(source.getCode());
        target.setName(source.getName());
        target.setPrice(source.getPrice());
        target.setStock(source.getStock());
        target.setVersion(source.getVersion());

        target.setCreatedDateMs(DatetimeUtil.toEpochMilli(source.getCreatedDate()));
        target.setCreatedDate(DatetimeUtil.format(source.getCreatedDate()));
        target.setCreatedDateAgo(DatetimeUtil.toTimeAgo(source.getCreatedDate()));
        target.setLastModifiedDateMs(DatetimeUtil.toEpochMilli(source.getLastModifiedDate()));
        target.setLastModifiedDate(DatetimeUtil.format(source.getLastModifiedDate()));
        target.setLastModifiedDateAgo(DatetimeUtil.toTimeAgo(source.getLastModifiedDate()));

        return target;
    }
}
