package io.tcbs.template.constants;

public final class LockKey {

    private LockKey() {}

    public static final String PREFIX = "lock:";

    public static final class Product {

        private Product() {}

        public static final String NAME = "product";
        public static final long WAIT_MILLIS = 3000;
    }
}
