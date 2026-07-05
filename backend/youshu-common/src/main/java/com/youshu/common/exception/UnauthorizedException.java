package com.youshu.common.exception;

/**
 * 未认证异常 — Token 缺失/过期/无效
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
