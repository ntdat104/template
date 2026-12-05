package io.tcbs.template.constants;

public final class CacheKey {

    private CacheKey() {}

    public static final String GLOBAL = "'global'";

    public static final class User {

        private User() {}

        public static final String NAME = "user";
        public static final long TTL_SECONDS = 600;
    }

    public static final class Setting {

        private Setting() {}

        public static final String NAME = "setting";
        public static final long TTL_SECONDS = 300;
    }
}
