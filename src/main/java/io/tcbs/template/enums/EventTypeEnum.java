package io.tcbs.template.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

@Getter
public enum EventTypeEnum {
    SYSTEM_CONFIGURATION_CREATED;

    public static EventTypeEnum fromString(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        for (EventTypeEnum type : EventTypeEnum.values()) {
            if (type.name().equals(text)) {
                return type;
            }
        }
        return null;
    }
}
