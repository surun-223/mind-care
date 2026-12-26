package com.mindcare.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.common.Result;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.UserUpdateDTO;
import com.mindcare.entity.SysPermission;
import com.mindcare.entity.SysUser;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.UserManageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserManageService userService;

    @Operation(summary = "分页查询用户")
    @GetMapping("/page")
    @RequirePermission("user:list")
    public Result<IPage<SysUser>> page(PageQuery query) {
        return Result.ok(userService.page(query));
    }

    @Operation(summary = "编辑用户与角色分配")
    @PutMapping
    @RequirePermission("user:edit")
    public Result<Void> update(@RequestBody UserUpdateDTO dto) {
        userService.update(dto);
        return Result.ok();
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    @RequirePermission("user:edit")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "咨询师认证审核")
    @PutMapping("/certify/{id}")
    @RequirePermission("user:edit")
    public Result<Void> certify(@PathVariable Long id, @RequestParam Integer certification) {
        userService.certify(id, certification);
        return Result.ok();
    }

    @Operation(summary = "全部权限点（分配菜单用）")
    @GetMapping("/permissions")
    @RequirePermission("user:list")
    public Result<List<SysPermission>> permissions() {
        return Result.ok(userService.allPermissions());
    }

    @Operation(summary = "获取管理员注册邀请码（仅超级管理员）")
    @GetMapping("/admin-code")
    @RequirePermission("user:list")
    public Result<String> adminCode() {
        return Result.ok(userService.getAdminCode());
    }

    @Operation(summary = "修改管理员注册邀请码（仅超级管理员）")
    @PutMapping("/admin-code")
    @RequirePermission("user:edit")
    public Result<Void> updateAdminCode(@RequestBody java.util.Map<String, String> body) {
        userService.updateAdminCode(body.get("code"));
        return Result.ok();
    }
}
