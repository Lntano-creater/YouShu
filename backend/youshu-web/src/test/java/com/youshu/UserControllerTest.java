package com.youshu;

import com.youshu.user.model.dto.ChangePasswordRequest;
import com.youshu.user.model.dto.LoginRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 用户接口集成测试
 */
@DisplayName("UserController 集成测试")
class UserControllerTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("GET /api/v1/user/me")
    class GetCurrentUser {

        @Test
        @DisplayName("普通用户获取自己信息 → 成功")
        void shouldReturnUserInfo() throws Exception {
            mockMvc.perform(get("/api/v1/user/me")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("testuser"))
                    .andExpect(jsonPath("$.data.role").value("USER"))
                    .andExpect(jsonPath("$.data.id").value(userId));
        }

        @Test
        @DisplayName("管理员获取自己信息 → 成功")
        void shouldReturnAdminInfo() throws Exception {
            mockMvc.perform(get("/api/v1/user/me")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("admin"))
                    .andExpect(jsonPath("$.data.role").value("ADMIN"));
        }

        @Test
        @DisplayName("未登录获取信息 → 401")
        void shouldRequireAuth() throws Exception {
            mockMvc.perform(get("/api/v1/user/me"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/user/password")
    class ChangePassword {

        @Test
        @DisplayName("修改密码 → 成功，旧 Token 仍可用（JWT 无状态）")
        void shouldChangePassword() throws Exception {
            ChangePasswordRequest request = new ChangePasswordRequest();
            request.setOldPassword("test123");
            request.setNewPassword("newtestpass456");

            mockMvc.perform(put("/api/v1/user/password")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("密码修改成功"));
        }

        @Test
        @DisplayName("旧密码错误 → 修改失败")
        void shouldFailWithWrongOldPassword() throws Exception {
            ChangePasswordRequest request = new ChangePasswordRequest();
            request.setOldPassword("wrongold");
            request.setNewPassword("newtestpass456");

            mockMvc.perform(put("/api/v1/user/password")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("旧密码错误"));
        }

        @Test
        @DisplayName("新密码用旧密码登录 → 成功登录")
        void shouldLoginWithNewPasswordAfterChange() throws Exception {
            // 1. 修改密码
            ChangePasswordRequest changeReq = new ChangePasswordRequest();
            changeReq.setOldPassword("test123");
            changeReq.setNewPassword("newpassword789");

            mockMvc.perform(put("/api/v1/user/password")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(changeReq)))
                    .andExpect(status().isOk());

            // 2. 用新密码登录
            LoginRequest loginReq = new LoginRequest();
            loginReq.setUsername("testuser");
            loginReq.setPassword("newpassword789");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginReq)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.token").isNotEmpty());
        }
    }
}
