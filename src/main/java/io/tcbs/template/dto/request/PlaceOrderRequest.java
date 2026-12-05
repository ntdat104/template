package io.tcbs.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PlaceOrderRequest extends BaseRequest {

    @NotBlank(message = "4000009")
    private String customerId;

    @Valid
    @NotNull(message = "4000010")
    private Item item;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Item {

        @NotBlank(message = "4000044")
        private String productCode;

        @NotNull(message = "4000048")
        @Min(value = 1, message = "4000048")
        private Integer quantity;
    }
}
