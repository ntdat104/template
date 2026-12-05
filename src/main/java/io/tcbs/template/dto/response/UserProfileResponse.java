package io.tcbs.template.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileResponse extends AbstractResponse {

    private String userId;
    private String displayName;
    private String language;
    private boolean includeDetail;
    private String loadedAt;
}
