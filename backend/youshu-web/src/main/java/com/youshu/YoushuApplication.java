package com.youshu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 有数 (YouShu) — 应用启动入口
 */
@SpringBootApplication
@MapperScan("com.youshu.**.mapper")
@EnableScheduling
public class YoushuApplication {

    public static void main(String[] args) {
        SpringApplication.run(YoushuApplication.class, args);
    }
}
