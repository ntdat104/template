package io.tcbs.template.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PurchaseProductRequest extends BaseRequest {

    @NotNull(message = "4000048")
    @Min(value = 1, message = "4000048")
    private Integer quantity;
}
