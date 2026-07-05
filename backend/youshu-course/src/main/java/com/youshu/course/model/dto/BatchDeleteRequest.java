package com.youshu.course.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量删除请求
 */
@Data
public class BatchDeleteRequest {

    @NotEmpty(message = "请选择要删除的课程")
    private List<Long> ids;
}
