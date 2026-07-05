package com.youshu.course.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量更新节次请求
 */
@Data
public class PeriodSettingBatchUpdateRequest {

    @NotBlank(message = "学期不能为空")
    private String semester;

    @NotEmpty(message = "节次列表不能为空")
    @Valid
    private List<PeriodSettingDTO> periods;
}
