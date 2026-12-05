package io.tcbs.template.service;

import io.tcbs.template.dto.request.UpdateUserProfileRequest;
import io.tcbs.template.dto.request.UserProfileQuery;
import io.tcbs.template.dto.response.UserProfileResponse;
import java.util.Map;

public interface TestRedisService {
    String getUserById(String userId);
    void updateUser(String userId, String newName);

    UserProfileResponse getUserProfile(UserProfileQuery query);

    void updateUserProfile(UpdateUserProfileRequest request);

    Map<String, String> getGlobalSettings();

    String getGlobalSetting(String key);

    void updateGlobalSetting(String key, String value);
}
