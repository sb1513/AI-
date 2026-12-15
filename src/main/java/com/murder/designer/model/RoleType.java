package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 角色在剧本中的定位。兼容大模型输出的常见变体（如 KILLER→MURDERER）。
 */
public enum RoleType {
    /** 受害者 */
    VICTIM,
    /** 凶手 */
    MURDERER,
    /** 普通角色（嫌疑人） */
    NORMAL;

    @JsonCreator
    public static RoleType fromString(String value) {
        if (value == null) return NORMAL;
        return switch (value.toUpperCase().trim()) {
            case "VICTIM" -> VICTIM;
            case "MURDERER", "KILLER", "MURDER", "ASSASSIN" -> MURDERER;
            default -> NORMAL;
        };
    }

    @JsonValue
    public String toValue() {
        return name();
    }
}
