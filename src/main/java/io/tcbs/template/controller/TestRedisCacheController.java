package io.tcbs.template.controller;

import io.tcbs.template.annotation.LogsActivity;
import io.tcbs.template.constants.UrlExternal;
import io.tcbs.template.dto.request.UpdateUserProfileRequest;
import io.tcbs.template.dto.request.UserProfileQuery;
import io.tcbs.template.dto.response.BaseResponse;
import io.tcbs.template.enums.LogType;
import io.tcbs.template.service.TestRedisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TestRedisCacheController {

    private final TestRedisService testRedisService;

    @LogsActivity(type = LogType.HTTP)
    @GetMapping(UrlExternal.TEST_REDIS_PATH)
    public BaseResponse<?> getUser(@PathVariable("id") String id) {
        long start = System.currentTimeMillis();
        String result = testRedisService.getUserById(id);
        long duration = System.currentTimeMillis() - start;
        var response = result + " (Thời gian xử lý: " + duration + " ms)";
        return BaseResponse.success(response);
    }

    @LogsActivity(type = LogType.HTTP)
    @DeleteMapping(UrlExternal.TEST_REDIS_PATH)
    public BaseResponse<?> evictUser(@PathVariable("id") String id) {
        testRedisService.updateUser(id, "Updated Name");
        var response = "Đã xóa cache cho userId: " + id;
        return BaseResponse.success(response);
    }

    @LogsActivity(type = LogType.HTTP)
    @GetMapping(UrlExternal.TEST_REDIS_PROFILE_PATH)
    public BaseResponse<?> getUserProfile(@Valid @ModelAttribute UserProfileQuery query) {
        return BaseResponse.success(testRedisService.getUserProfile(query));
    }

    @LogsActivity(type = LogType.HTTP)
    @PutMapping(UrlExternal.TEST_REDIS_PROFILE_PATH)
    public BaseResponse<?> updateUserProfile(@Valid @RequestBody UpdateUserProfileRequest request) {
        testRedisService.updateUserProfile(request);
        return BaseResponse.success("Đã tăng version cache cho userId: " + request.getUser().getId());
    }

    @LogsActivity(type = LogType.HTTP)
    @GetMapping(UrlExternal.TEST_REDIS_SETTING_PATH)
    public BaseResponse<?> getGlobalSettings() {
        return BaseResponse.success(testRedisService.getGlobalSettings());
    }

    @LogsActivity(type = LogType.HTTP)
    @GetMapping(UrlExternal.TEST_REDIS_SETTING_DETAIL_PATH)
    public BaseResponse<?> getGlobalSetting(@PathVariable("key") String key) {
        return BaseResponse.success(testRedisService.getGlobalSetting(key));
    }

    @LogsActivity(type = LogType.HTTP)
    @PutMapping(UrlExternal.TEST_REDIS_SETTING_DETAIL_PATH)
    public BaseResponse<?> updateGlobalSetting(@PathVariable("key") String key, @RequestParam("value") String value) {
        testRedisService.updateGlobalSetting(key, value);
        return BaseResponse.success("Đã tăng version cache global cho setting");
    }
}
