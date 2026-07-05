package com.youshu.user.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息响应
 */
@Data
@Builder
public class UserInfo {

    private Long id;
    private String username;
    private String role;
    private String avatar;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;
}
