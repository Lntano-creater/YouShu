package com.youshu.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 计划重要性等级
 */
@Getter
public enum Importance {

    URGENT("URGENT", "特别重要"),
    IMPORTANT("IMPORTANT", "重要"),
    NORMAL("NORMAL", "普通");

    @EnumValue
    @JsonValue
    private final String value;

    private final String label;

    Importance(String value, String label) {
        this.value = value;
        this.label = label;
    }
}
