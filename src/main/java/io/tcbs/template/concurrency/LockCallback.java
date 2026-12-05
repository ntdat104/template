package io.tcbs.template.concurrency;

@FunctionalInterface
public interface LockCallback<T> {
    T doInLock() throws Throwable;
}
