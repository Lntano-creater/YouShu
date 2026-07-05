package com.youshu.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 计划状态
 */
@Getter
public enum PlanStatus {

    TODO("TODO", "待开始"),
    IN_PROGRESS("IN_PROGRESS", "进行中"),
    DONE("DONE", "已完成");

    @EnumValue
    @JsonValue
    private final String value;

    private final String label;

    PlanStatus(String value, String label) {
        this.value = value;
        this.label = label;
    }
}
