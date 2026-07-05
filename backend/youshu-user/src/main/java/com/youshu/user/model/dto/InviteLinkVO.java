package com.youshu.user.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邀请链接视图对象
 */
@Data
@Builder
public class InviteLinkVO {

    private Long id;
    private String code;
    private Boolean isUsed;
    private String usedByUsername;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}
