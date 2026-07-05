package com.youshu.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邀请链接实体
 */
@Data
@TableName("`invite_link`")
public class InviteLink {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一邀请码 */
    private String code;

    /** 创建者（管理员）ID */
    private Long createdBy;

    /** 是否已被使用 */
    private Boolean isUsed;

    /** 使用者 ID */
    private Long usedBy;

    /** 过期时间，null 表示永不过期 */
    private LocalDateTime expiresAt;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
