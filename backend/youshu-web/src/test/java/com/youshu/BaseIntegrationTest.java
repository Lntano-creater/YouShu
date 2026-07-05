package com.youshu;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.youshu.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 集成测试基类 — 初始化 H2 测试数据，提供 Token 和 MockMvc
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JwtTokenProvider jwtTokenProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    protected String adminToken;
    protected String userToken;
    protected Long adminId;
    protected Long userId;

    @BeforeEach
    void setUp() {
        // 清理旧测试数据（注意外键依赖顺序：先子表后父表）
        jdbcTemplate.execute("DELETE FROM sub_task");
        jdbcTemplate.execute("DELETE FROM `plan`");
        jdbcTemplate.execute("DELETE FROM period_setting");
        jdbcTemplate.execute("DELETE FROM course");
        jdbcTemplate.execute("DELETE FROM invite_link");
        jdbcTemplate.execute("DELETE FROM `bill_template`");
        jdbcTemplate.execute("DELETE FROM `bill`");
        jdbcTemplate.execute("DELETE FROM `fixed_expense`");
        jdbcTemplate.execute("DELETE FROM `category` WHERE user_id IS NOT NULL");
        jdbcTemplate.execute("DELETE FROM `user`");

        // 重置自增 ID（H2）
        jdbcTemplate.execute("ALTER TABLE `user` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE invite_link ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE course ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE period_setting ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `plan` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE sub_task ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `bill` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `fixed_expense` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `category` ALTER COLUMN id RESTART WITH 7");
        jdbcTemplate.execute("ALTER TABLE `bill_template` ALTER COLUMN id RESTART WITH 1");

        // 插入系统预设分类（H2 不走 Flyway INSERT）
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '餐饮', '🍜', '#E74C3C', 1, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '交通', '🚌', '#3498DB', 2, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '购物', '🛒', '#E91E63', 3, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '娱乐', '🎮', '#9B59B6', 4, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '学习', '📚', '#2ECC71', 5, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '其他', '📦', '#95A5A6', 6, TRUE)");

        // 创建管理员（密码：youshu123）
        String adminHash = passwordEncoder.encode("youshu123");
        jdbcTemplate.update(
                "INSERT INTO `user` (username, password_hash, role) VALUES (?, ?, ?)",
                "admin", adminHash, "ADMIN"
        );
        adminId = jdbcTemplate.queryForObject(
                "SELECT id FROM `user` WHERE username = 'admin'", Long.class);
        adminToken = jwtTokenProvider.generateToken(adminId, "ADMIN");

        // 创建普通用户（密码：test123）
        String userHash = passwordEncoder.encode("test123");
        jdbcTemplate.update(
                "INSERT INTO `user` (username, password_hash, role) VALUES (?, ?, ?)",
                "testuser", userHash, "USER"
        );
        userId = jdbcTemplate.queryForObject(
                "SELECT id FROM `user` WHERE username = 'testuser'", Long.class);
        userToken = jwtTokenProvider.generateToken(userId, "USER");

        // 创建测试邀请码
        jdbcTemplate.update(
                "INSERT INTO invite_link (code, created_by, is_used) VALUES (?, ?, FALSE)",
                "TESTCODE1234", adminId
        );
        jdbcTemplate.update(
                "INSERT INTO invite_link (code, created_by, is_used, used_by) VALUES (?, ?, TRUE, ?)",
                "USEDCODE5678", adminId, userId
        );
        jdbcTemplate.update(
                "INSERT INTO invite_link (code, created_by, is_used, expires_at) VALUES (?, ?, FALSE, ?)",
                "EXPIREDCODE9", adminId, java.sql.Timestamp.valueOf("2020-01-01 00:00:00")
        );
    }
}
