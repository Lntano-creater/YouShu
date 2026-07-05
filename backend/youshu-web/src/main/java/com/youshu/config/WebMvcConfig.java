package com.youshu.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * Web MVC 配置 — 静态资源映射（头像等上传文件）
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${youshu.upload.avatar-path:./uploads/avatars/}")
    private String avatarPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 确保上传目录存在
        File dir = new File(avatarPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 映射 /uploads/avatars/** 到本地文件系统
        String location = dir.getAbsolutePath();
        if (!location.endsWith("/") && !location.endsWith("\\")) {
            location += File.separator;
        }
        registry.addResourceHandler("/uploads/avatars/**")
                .addResourceLocations("file:" + location);
    }
}
