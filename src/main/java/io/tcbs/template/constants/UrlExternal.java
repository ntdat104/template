package io.tcbs.template.constants;

public class UrlExternal {

    private UrlExternal() {}

    public static final String TEST_THREAD = "/api/v1/thread";
    public static final String TEST_ASYNC_VIRTUAL_THREAD = "/api/v1/thread/virtual";
    public static final String TEST_ASYNC_PLATFORM_THREAD = "/api/v1/thread/platform";

    public static final String TEST_PATH = "/api/v1/test";
    public static final String TEST_V2_PATH = "/api/v2/test";
    public static final String TEST_PATH_VARIABLE = "/api/v1/test/{id}";
    public static final String TEST_REQUEST_PARAM = "/api/v1/test/request-param";

    public static final String TEST_RANDOMUSER_GENERATE = "/api/v1/randomuser/generate";

    public static final String TEST_SYSTEM_CONFIG_PATH = "/api/v1/system/config";

    public static final String TEST_REDIS_PATH = "/api/v1/redis/{id}";
    public static final String TEST_REDIS_PROFILE_PATH = "/api/v1/redis/profiles";
    public static final String TEST_REDIS_SETTING_PATH = "/api/v1/redis/settings";
    public static final String TEST_REDIS_SETTING_DETAIL_PATH = "/api/v1/redis/settings/{key}";

    public static final String TEST_LOCK_PRODUCT_PATH = "/api/v1/lock/products";
    public static final String TEST_LOCK_PRODUCT_DETAIL_PATH = "/api/v1/lock/products/{code}";
    public static final String TEST_LOCK_OPTIMISTIC_PURCHASE_PATH = "/api/v1/lock/products/{code}/optimistic/purchase";
    public static final String TEST_LOCK_DISTRIBUTED_PURCHASE_PATH = "/api/v1/lock/products/{code}/distributed/purchase";
    public static final String TEST_LOCK_ORDER_PATH = "/api/v1/lock/orders";
    public static final String TEST_LOCK_PURCHASE_BURST_PATH = "/api/v1/lock/products/{code}/burst";

    public static final String TEST_SEMAPHORE_LOCAL_PATH = "/api/v1/semaphore/local/{orderId}";
    public static final String TEST_SEMAPHORE_LOCAL_FALLBACK_PATH = "/api/v1/semaphore/local/fallback/{orderId}";
    public static final String TEST_SEMAPHORE_LOCAL_NOTIFY_PATH = "/api/v1/semaphore/local/notify/{userId}";
    public static final String TEST_SEMAPHORE_LOCAL_BURST_PATH = "/api/v1/semaphore/local/burst";

    public static final String TEST_SEMAPHORE_DISTRIBUTED_PATH = "/api/v1/semaphore/distributed/{orderId}";
    public static final String TEST_SEMAPHORE_DISTRIBUTED_BURST_PATH = "/api/v1/semaphore/distributed/burst";
    public static final String TEST_SEMAPHORE_DISTRIBUTED_BLOCKING_PATH = "/api/v1/semaphore/distributed/blocking/{orderId}";
    public static final String TEST_SEMAPHORE_DISTRIBUTED_BLOCKING_BURST_PATH = "/api/v1/semaphore/distributed/blocking/burst";
}
