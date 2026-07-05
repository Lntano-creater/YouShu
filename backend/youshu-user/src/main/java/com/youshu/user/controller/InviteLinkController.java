package com.youshu.user.controller;

import com.youshu.common.PageResult;
import com.youshu.common.Result;
import com.youshu.user.model.dto.InviteLinkVO;
import com.youshu.user.service.InviteLinkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 邀请链接接口
 */
@Tag(name = "邀请链接", description = "邀请码生成与校验")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InviteLinkController {

    private final InviteLinkService inviteLinkService;

    // ---- 管理员接口 ----

    @Operation(summary = "生成邀请链接（管理员）")
    @PostMapping("/admin/invites")
    public Result<InviteLinkVO> generate() {
        InviteLinkVO vo = inviteLinkService.generate();
        return Result.ok(vo, "邀请链接已生成");
    }

    @Operation(summary = "邀请链接列表（管理员）")
    @GetMapping("/admin/invites")
    public Result<PageResult<InviteLinkVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<InviteLinkVO> result = inviteLinkService.list(page, pageSize);
        return Result.ok(result);
    }

    @Operation(summary = "删除邀请链接（管理员）")
    @DeleteMapping("/admin/invites/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        inviteLinkService.delete(id);
        return Result.ok(null, "邀请链接已删除");
    }

    // ---- 公开接口 ----

    @Operation(summary = "校验邀请码有效性（公开）")
    @GetMapping("/invites/validate/{code}")
    public Result<Boolean> validate(@PathVariable String code) {
        boolean valid = inviteLinkService.validate(code);
        return Result.ok(valid, "邀请码有效");
    }
}
