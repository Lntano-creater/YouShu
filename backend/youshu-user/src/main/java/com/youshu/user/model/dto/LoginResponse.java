package com.youshu.user.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    /** JWT Token */
    private String token;

    /** 用户名 */
    private String username;

    /** 用户 ID */
    private Long userId;
}
