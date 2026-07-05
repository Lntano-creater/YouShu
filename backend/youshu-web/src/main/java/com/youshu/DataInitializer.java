package com.youshu;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 应用启动时初始化默认数据（仅非 test 环境执行）
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Profile("!test")
public class DataInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        initAdminUser();
    }

    /**
     * 初始化默认管理员账号（admin / youshu123）
     * 仅在 admin 用户不存在时创建
     */
    private void initAdminUser() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM `user` WHERE `username` = 'admin'", Integer.class);

        if (count != null && count > 0) {
            log.info("管理员账号已存在，跳过初始化");
            return;
        }

        String passwordHash = passwordEncoder.encode("youshu123");
        jdbcTemplate.update(
                "INSERT INTO `user` (`username`, `password_hash`, `role`) VALUES (?, ?, ?)",
                "admin", passwordHash, "ADMIN");

        log.info("默认管理员已创建: admin / youshu123（请尽快修改密码！）");
    }
}
