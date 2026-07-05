package com.youshu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 节次设置接口集成测试
 */
@DisplayName("PeriodSettingController 集成测试")
class PeriodSettingControllerTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("GET /api/v1/period-settings — 获取节次（懒初始化）")
    class GetPeriodSettings {

        @Test
        @DisplayName("首次请求 → 自动创建 12 节默认模板")
        void shouldAutoInit() throws Exception {
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(12))
                    .andExpect(jsonPath("$.data[0].periodNumber").value(1))
                    .andExpect(jsonPath("$.data[0].label").value("第1节"));
        }

        @Test
        @DisplayName("再次请求 → 不重复创建")
        void shouldNotDuplicate() throws Exception {
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));

            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }

        @Test
        @DisplayName("不同学期 → 各自独立")
        void shouldIsolateBySemester() throws Exception {
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));

            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-2"))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/period-settings/reset — 恢复默认")
    class ResetPeriodSettings {

        @Test
        @DisplayName("重置为默认 → 返回 12 节")
        void shouldResetToDefault() throws Exception {
            mockMvc.perform(post("/api/v1/period-settings/reset")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }
    }
}
