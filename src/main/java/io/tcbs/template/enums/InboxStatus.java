package io.tcbs.template.enums;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;

@Getter
public enum InboxStatus {
    PENDING(1, "PENDING"),
    PROCESSING(2, "PROCESSING"),
    SUCCESS(3, "SUCCESS"),
    FAILED(4, "FAILED");

    private final Integer id;
    private final String value;

    InboxStatus(Integer id, String value) {
        this.id = id;
        this.value = value;
    }

    private static <K> Map<K, InboxStatus> buildLookupMap(Function<InboxStatus, K> keyExtractor) {
        return Stream.of(values()).collect(Collectors.toUnmodifiableMap(keyExtractor, Function.identity()));
    }

    private static final Map<Integer, InboxStatus> ID_MAP = buildLookupMap(InboxStatus::getId);
    private static final Map<String, InboxStatus> VALUE_MAP = buildLookupMap(InboxStatus::getValue);

    public static InboxStatus findById(Integer id, InboxStatus defaultValue) {
        return ID_MAP.getOrDefault(id, defaultValue);
    }

    public static InboxStatus findById(Integer id) {
        return findById(id, null);
    }

    public static InboxStatus findByValue(String value, InboxStatus defaultValue) {
        return VALUE_MAP.getOrDefault(value, defaultValue);
    }

    public static InboxStatus findByValue(String value) {
        return findByValue(value, null);
    }
}
