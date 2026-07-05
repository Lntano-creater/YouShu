package com.youshu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.common.PageResult;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import com.youshu.user.entity.InviteLink;
import com.youshu.user.entity.User;
import com.youshu.user.mapper.InviteLinkMapper;
import com.youshu.user.mapper.UserMapper;
import com.youshu.user.model.dto.InviteLinkVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 邀请链接服务 — 生成、列表、校验、删除
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InviteLinkService {

    private final InviteLinkMapper inviteLinkMapper;
    private final UserMapper userMapper;

    /**
     * 管理员生成邀请链接
     */
    @Transactional
    public InviteLinkVO generate() {
        Long adminId = UserContext.getUserId();
        if (adminId == null) {
            throw new BusinessException(401, "未登录");
        }

        // 确保是管理员
        String role = UserContext.getRole();
        if (!"ADMIN".equals(role)) {
            throw new BusinessException(403, "仅管理员可生成邀请链接");
        }

        InviteLink link = new InviteLink();
        link.setCode(generateCode());
        link.setCreatedBy(adminId);
        link.setIsUsed(false);
        link.setCreatedAt(LocalDateTime.now());
        inviteLinkMapper.insert(link);

        log.info("管理员生成邀请链接: code={}, adminId={}", link.getCode(), adminId);

        return toVO(link);
    }

    /**
     * 管理员查看邀请链接列表
     */
    public PageResult<InviteLinkVO> list(int page, int pageSize) {
        Long adminId = UserContext.getUserId();
        if (adminId == null) {
            throw new BusinessException(401, "未登录");
        }

        String role = UserContext.getRole();
        if (!"ADMIN".equals(role)) {
            throw new BusinessException(403, "仅管理员可查看邀请链接列表");
        }

        Page<InviteLink> result = inviteLinkMapper.selectPage(
                new Page<>(page, pageSize),
                new LambdaQueryWrapper<InviteLink>()
                        .orderByDesc(InviteLink::getCreatedAt)
        );

        List<InviteLinkVO> records = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 管理员删除邀请链接
     */
    public void delete(Long id) {
        String role = UserContext.getRole();
        if (!"ADMIN".equals(role)) {
            throw new BusinessException(403, "仅管理员可删除邀请链接");
        }

        InviteLink link = inviteLinkMapper.selectById(id);
        if (link == null) {
            throw new BusinessException(404, "邀请链接不存在");
        }

        inviteLinkMapper.deleteById(id);
        log.info("管理员删除邀请链接: code={}, id={}", link.getCode(), id);
    }

    /**
     * 公开接口 — 校验邀请码是否有效（用于注册页预校验）
     */
    public boolean validate(String code) {
        InviteLink link = inviteLinkMapper.selectOne(
                new LambdaQueryWrapper<InviteLink>()
                        .eq(InviteLink::getCode, code)
        );

        if (link == null) {
            throw new BusinessException("邀请码无效");
        }

        if (Boolean.TRUE.equals(link.getIsUsed())) {
            throw new BusinessException("该邀请码已被使用");
        }

        if (link.getExpiresAt() != null
                && link.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("该邀请码已过期");
        }

        return true;
    }

    // ---- 私有方法 ----

    /**
     * 生成唯一邀请码（12 位字母数字）
     */
    private String generateCode() {
        return UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }

    /**
     * Entity → VO
     */
    private InviteLinkVO toVO(InviteLink link) {
        String usedByUsername = null;
        if (link.getUsedBy() != null) {
            User user = userMapper.selectById(link.getUsedBy());
            usedByUsername = user != null ? user.getUsername() : null;
        }

        return InviteLinkVO.builder()
                .id(link.getId())
                .code(link.getCode())
                .isUsed(link.getIsUsed())
                .usedByUsername(usedByUsername)
                .expiresAt(link.getExpiresAt())
                .createdAt(link.getCreatedAt())
                .build();
    }
}
