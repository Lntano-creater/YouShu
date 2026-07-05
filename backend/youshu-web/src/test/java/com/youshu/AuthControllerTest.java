package com.youshu;

import com.youshu.user.model.dto.LoginRequest;
import com.youshu.user.model.dto.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 认证接口集成测试
 */
@DisplayName("AuthController 集成测试")
class AuthControllerTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class Login {

        @Test
        @DisplayName("正常登录 → 返回 Token + 用户信息")
        void shouldLoginSuccessfully() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("testuser");
            request.setPassword("test123");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.token").isNotEmpty())
                    .andExpect(jsonPath("$.data.username").value("testuser"))
                    .andExpect(jsonPath("$.data.userId").isNumber());
        }

        @Test
        @DisplayName("错误密码 → 返回 400")
        void shouldFailWithWrongPassword() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("testuser");
            request.setPassword("wrongpassword");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("用户名或密码错误"));
        }

        @Test
        @DisplayName("不存在的用户 → 返回 400")
        void shouldFailWithNonexistentUser() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("nobody");
            request.setPassword("test123");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("用户名为空 → 校验失败")
        void shouldFailWithEmptyUsername() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("");
            request.setPassword("test123");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("密码为空 → 校验失败")
        void shouldFailWithEmptyPassword() throws Exception {
            LoginRequest request = new LoginRequest();
            request.setUsername("testuser");
            request.setPassword("");

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class Register {

        @Test
        @DisplayName("正常注册 → 成功")
        void shouldRegisterSuccessfully() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("TESTCODE1234");
            request.setUsername("newuser");
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("注册成功"));
        }

        @Test
        @DisplayName("无效邀请码 → 注册失败")
        void shouldFailWithInvalidInviteCode() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("INVALIDCODE");
            request.setUsername("newuser");
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("邀请码无效"));
        }

        @Test
        @DisplayName("已使用的邀请码 → 注册失败")
        void shouldFailWithUsedInviteCode() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("USEDCODE5678");
            request.setUsername("newuser");
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("该邀请码已被使用"));
        }

        @Test
        @DisplayName("已过期的邀请码 → 注册失败")
        void shouldFailWithExpiredInviteCode() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("EXPIREDCODE9");
            request.setUsername("newuser");
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("该邀请码已过期"));
        }

        @Test
        @DisplayName("用户名已被占用 → 注册失败")
        void shouldFailWithDuplicateUsername() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("TESTCODE1234");
            request.setUsername("testuser"); // 已存在
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("用户名已被占用"));
        }

        @Test
        @DisplayName("用户名为空 → 校验失败")
        void shouldFailWithEmptyUsername() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("TESTCODE1234");
            request.setUsername("");
            request.setPassword("newpass123");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("密码过短 → 校验失败")
        void shouldFailWithShortPassword() throws Exception {
            RegisterRequest request = new RegisterRequest();
            request.setInviteCode("TESTCODE1234");
            request.setUsername("newuser");
            request.setPassword("12345"); // 小于 6 位

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }
}
