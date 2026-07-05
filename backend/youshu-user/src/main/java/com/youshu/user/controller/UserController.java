package com.youshu.user.controller;

import com.youshu.common.Result;
import com.youshu.user.model.dto.ChangePasswordRequest;
import com.youshu.user.model.dto.UserInfo;
import com.youshu.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户接口 — 个人信息、修改密码、头像上传
 */
@Tag(name = "用户", description = "个人信息管理")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<UserInfo> me() {
        UserInfo userInfo = userService.getCurrentUser();
        return Result.ok(userInfo);
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return Result.ok(null, "密码修改成功");
    }

    @Operation(summary = "上传头像")
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String avatarUrl = userService.updateAvatar(file);
        return Result.ok(avatarUrl, "头像上传成功");
    }
}
