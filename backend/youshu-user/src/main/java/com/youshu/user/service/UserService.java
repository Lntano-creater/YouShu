package com.youshu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.JwtTokenProvider;
import com.youshu.security.UserContext;
import com.youshu.user.entity.InviteLink;
import com.youshu.user.entity.User;
import com.youshu.user.mapper.InviteLinkMapper;
import com.youshu.user.mapper.UserMapper;
import com.youshu.user.model.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 用户服务 — 注册、登录、改密、信息查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final InviteLinkMapper inviteLinkMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${youshu.upload.avatar-path:./uploads/avatars/}")
    private String avatarPath;

    /** 允许的头像文件类型 */
    private static final List<String> ALLOWED_TYPES = Arrays.asList(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );
    private static final long MAX_SIZE = 2 * 1024 * 1024; // 2MB

    /**
     * 用户注册
     * 1. 校验邀请码有效性
     * 2. 检查用户名是否已存在
     * 3. 创建用户
     * 4. 标记邀请码已使用
     */
    @Transactional
    public void register(RegisterRequest request) {
        // 1. 校验邀请码
        InviteLink inviteLink = inviteLinkMapper.selectOne(
                new LambdaQueryWrapper<InviteLink>()
                        .eq(InviteLink::getCode, request.getInviteCode())
        );

        if (inviteLink == null) {
            throw new BusinessException("邀请码无效");
        }

        if (Boolean.TRUE.equals(inviteLink.getIsUsed())) {
            throw new BusinessException("该邀请码已被使用");
        }

        if (inviteLink.getExpiresAt() != null
                && inviteLink.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("该邀请码已过期");
        }

        // 2. 检查用户名唯一性
        Long existingCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, request.getUsername())
        );
        if (existingCount > 0) {
            throw new BusinessException("用户名已被占用");
        }

        // 3. 创建用户
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);

        // 4. 标记邀请码已使用
        inviteLink.setIsUsed(true);
        inviteLink.setUsedBy(user.getId());
        inviteLinkMapper.updateById(inviteLink);

        log.info("新用户注册成功: username={}, id={}", user.getUsername(), user.getId());
    }

    /**
     * 用户登录
     * 验证凭证 → 签发 JWT → 更新最后登录时间
     */
    public LoginResponse login(LoginRequest request) {
        // 1. 查找用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, request.getUsername())
        );

        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }

        if (Boolean.FALSE.equals(user.getIsActive())) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }

        // 2. 验证密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("用户名或密码错误");
        }

        // 3. 签发 JWT
        String token = jwtTokenProvider.generateToken(user.getId(), user.getRole());

        // 4. 更新最后登录时间
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("用户登录成功: username={}, id={}", user.getUsername(), user.getId());

        return new LoginResponse(token, user.getUsername(), user.getId());
    }

    /**
     * 修改密码
     */
    public void changePassword(ChangePasswordRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 验证旧密码
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException("旧密码错误");
        }

        // 更新密码
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);

        log.info("用户密码已修改: userId={}", userId);
    }

    /**
     * 获取当前登录用户信息
     */
    public UserInfo getCurrentUser() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        return UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    /**
     * 上传/更新用户头像
     * 1. 校验文件类型和大小
     * 2. 保存到本地目录
     * 3. 更新 user.avatar 字段
     * 4. 返回头像访问 URL
     */
    public String updateAvatar(MultipartFile file) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }

        // 校验文件类型
        if (file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new BusinessException("仅支持 JPG、PNG、GIF、WebP 格式的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("图片大小不能超过 2MB");
        }

        // 生成唯一文件名
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }
        String fileName = "avatar_" + userId + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;

        // 确保目录存在
        File dir = new File(avatarPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 保存文件
        File dest = new File(dir, fileName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            log.error("头像保存失败: userId={}", userId, e);
            throw new BusinessException("头像上传失败，请重试");
        }

        // 更新数据库
        String avatarUrl = "/uploads/avatars/" + fileName;
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 删除旧头像文件
        if (user.getAvatar() != null && user.getAvatar().startsWith("/uploads/avatars/")) {
            File oldFile = new File(avatarPath, user.getAvatar().replace("/uploads/avatars/", ""));
            if (oldFile.exists()) {
                oldFile.delete();
            }
        }

        user.setAvatar(avatarUrl);
        userMapper.updateById(user);

        log.info("用户头像已更新: userId={}, avatar={}", userId, avatarUrl);
        return avatarUrl;
    }
}
