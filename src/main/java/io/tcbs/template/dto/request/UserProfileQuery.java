package io.tcbs.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserProfileQuery extends BaseRequest {

    @Valid
    @NotNull(message = "4000009")
    private UserReference user;

    private String language = "vi";

    private boolean includeDetail;
}
