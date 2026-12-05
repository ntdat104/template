package io.tcbs.template.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateProductRequest extends BaseRequest {

    @NotBlank(message = "4000044")
    @Size(max = 64, message = "4000044")
    private String code;

    @NotBlank(message = "4000045")
    @Size(max = 255, message = "4000045")
    private String name;

    @NotNull(message = "4000046")
    @DecimalMin(value = "0", message = "4000046")
    private BigDecimal price;

    @NotNull(message = "4000047")
    @Min(value = 0, message = "4000047")
    private Integer stock;
}
