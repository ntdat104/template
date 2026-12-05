package io.tcbs.template.dto.request;

import jakarta.validation.constraints.DecimalMin;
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
public class UpdateProductRequest extends BaseRequest {

    @NotBlank(message = "4000045")
    @Size(max = 255, message = "4000045")
    private String name;

    @NotNull(message = "4000046")
    @DecimalMin(value = "0", message = "4000046")
    private BigDecimal price;

    @NotNull(message = "4000049")
    private Long version;
}
