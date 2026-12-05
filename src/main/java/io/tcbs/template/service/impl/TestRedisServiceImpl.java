package io.tcbs.template.service.impl;

import io.tcbs.template.annotation.BumpVersion;
import io.tcbs.template.annotation.LogsActivity;
import io.tcbs.template.annotation.VersionCache;
import io.tcbs.template.constants.CacheKey;
import io.tcbs.template.dto.request.UpdateUserProfileRequest;
import io.tcbs.template.dto.request.UserProfileQuery;
import io.tcbs.template.dto.response.UserProfileResponse;
import io.tcbs.template.service.TestRedisService;
import io.tcbs.template.util.DatetimeUtil;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class TestRedisServiceImpl implements TestRedisService {

    @Override
    @VersionCache(
        entity = CacheKey.User.NAME,
        userId = "#userId",
        includeMethodName = true,
        ttl = CacheKey.User.TTL_SECONDS,
        unit = TimeUnit.SECONDS
    )
    @LogsActivity
    public String getUserById(String userId) {
        simulateSlowService();
        return "User details for ID: " + userId;
    }

    @Override
    @LogsActivity
    @BumpVersion(entity = CacheKey.User.NAME, userId = "#userId")
    public void updateUser(String userId, String newName) {}

    @Override
    @VersionCache(
        entity = CacheKey.User.NAME,
        userId = "#query.user.id",
        extraKeys = { "#query.language", "#query.includeDetail" },
        includeMethodName = true,
        ttl = CacheKey.User.TTL_SECONDS,
        unit = TimeUnit.SECONDS
    )
    @LogsActivity
    public UserProfileResponse getUserProfile(UserProfileQuery query) {
        simulateSlowService();
        var response = new UserProfileResponse();
        response.setUserId(query.getUser().getId());
        response.setDisplayName("User " + query.getUser().getId());
        response.setLanguage(query.getLanguage());
        response.setIncludeDetail(query.isIncludeDetail());
        response.setLoadedAt(DatetimeUtil.format(Instant.now()));
        return response;
    }

    @Override
    @LogsActivity
    @BumpVersion(entity = CacheKey.User.NAME, userId = "#request.user.id")
    public void updateUserProfile(UpdateUserProfileRequest request) {}

    @Override
    @VersionCache(
        entity = CacheKey.Setting.NAME,
        userId = CacheKey.GLOBAL,
        includeMethodName = true,
        ttl = CacheKey.Setting.TTL_SECONDS,
        unit = TimeUnit.SECONDS
    )
    @LogsActivity
    public Map<String, String> getGlobalSettings() {
        simulateSlowService();
        Map<String, String> settings = new LinkedHashMap<>();
        settings.put("maintenanceMode", "false");
        settings.put("defaultLanguage", "vi");
        settings.put("loadedAt", DatetimeUtil.format(Instant.now()));
        return settings;
    }

    @Override
    @VersionCache(
        entity = CacheKey.Setting.NAME,
        userId = CacheKey.GLOBAL,
        extraKeys = { "#key" },
        includeMethodName = true,
        ttl = CacheKey.Setting.TTL_SECONDS,
        unit = TimeUnit.SECONDS
    )
    @LogsActivity
    public String getGlobalSetting(String key) {
        simulateSlowService();
        return key + " loaded at " + DatetimeUtil.format(Instant.now());
    }

    @Override
    @LogsActivity
    @BumpVersion(entity = CacheKey.Setting.NAME, userId = CacheKey.GLOBAL)
    public void updateGlobalSetting(String key, String value) {}

    private void simulateSlowService() {
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
