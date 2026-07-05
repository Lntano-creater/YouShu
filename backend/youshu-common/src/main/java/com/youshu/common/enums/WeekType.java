package com.youshu.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 课程周类型
 */
@Getter
public enum WeekType {

    ALL("ALL", "每周"),
    ODD("ODD", "单周"),
    EVEN("EVEN", "双周");

    @EnumValue
    @JsonValue
    private final String value;

    private final String label;

    WeekType(String value, String label) {
        this.value = value;
        this.label = label;
    }
}
