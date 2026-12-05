package io.tcbs.template.dto.response;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse extends AbstractResponse {

    private Long id;
    private String code;
    private String name;
    private BigDecimal price;
    private Integer stock;
    private Long version;
}
