package io.tcbs.template.constants;

public final class RetryConfig {

    private RetryConfig() {}

    public static final class OptimisticLock {

        private OptimisticLock() {}

        public static final long MAX_RETRIES = 5;
        public static final long DELAY_MILLIS = 20;
        public static final long JITTER_MILLIS = 10;
        public static final double MULTIPLIER = 2;
        public static final long MAX_DELAY_MILLIS = 200;
    }
}
