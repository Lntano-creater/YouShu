package com.youshu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 邀请链接接口集成测试
 */
@DisplayName("InviteLinkController 集成测试")
class InviteLinkControllerTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("GET /api/v1/invites/validate/{code}（公开）")
    class Validate {

        @Test
        @DisplayName("有效邀请码 → 返回有效")
        void shouldValidateValidCode() throws Exception {
            mockMvc.perform(get("/api/v1/invites/validate/TESTCODE1234"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value(true));
        }

        @Test
        @DisplayName("无效邀请码 → 返回错误")
        void shouldFailWithInvalidCode() throws Exception {
            mockMvc.perform(get("/api/v1/invites/validate/INVALID"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("已使用的邀请码 → 返回错误")
        void shouldFailWithUsedCode() throws Exception {
            mockMvc.perform(get("/api/v1/invites/validate/USEDCODE5678"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/admin/invites（管理员）")
    class Generate {

        @Test
        @DisplayName("管理员生成邀请码 → 成功")
        void shouldGenerateInviteCode() throws Exception {
            mockMvc.perform(post("/api/v1/admin/invites")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.code").isNotEmpty())
                    .andExpect(jsonPath("$.data.isUsed").value(false));
        }

        @Test
        @DisplayName("普通用户生成邀请码 → 403")
        void shouldForbidNormalUser() throws Exception {
            mockMvc.perform(post("/api/v1/admin/invites")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("未登录生成邀请码 → 401")
        void shouldRequireAuth() throws Exception {
            mockMvc.perform(post("/api/v1/admin/invites")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/admin/invites（管理员）")
    class List {

        @Test
        @DisplayName("管理员查看列表 → 返回邀请码列表")
        void shouldListInviteCodes() throws Exception {
            mockMvc.perform(get("/api/v1/admin/invites")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(3));
        }

        @Test
        @DisplayName("普通用户查看列表 → 403")
        void shouldForbidNormalUser() throws Exception {
            mockMvc.perform(get("/api/v1/admin/invites")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/admin/invites/{id}（管理员）")
    class Delete {

        @Test
        @DisplayName("管理员删除邀请码 → 成功")
        void shouldDeleteInviteCode() throws Exception {
            mockMvc.perform(delete("/api/v1/admin/invites/1")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("普通用户删除邀请码 → 403")
        void shouldForbidNormalUser() throws Exception {
            mockMvc.perform(delete("/api/v1/admin/invites/1")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isForbidden());
        }
    }
}
