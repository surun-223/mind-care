package com.mindcare.controller;

import com.mindcare.common.Result;
import com.mindcare.dto.LoginDTO;
import com.mindcare.dto.ProfileUpdateDTO;
import com.mindcare.dto.RegisterDTO;
import com.mindcare.service.AuthService;
import com.mindcare.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "登录，返回 JWT")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    @Operation(summary = "注册（学生/咨询师）")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return Result.ok();
    }

    @Operation(summary = "获取当前登录用户")
    @GetMapping("/me")
    public Result<LoginVO> me() {
        return Result.ok(authService.currentUser());
    }

    @Operation(summary = "修改密码")
    @PostMapping("/password")
    public Result<Void> password(@RequestBody Map<String, String> body) {
        authService.changePassword(body.get("oldPassword"), body.get("newPassword"));
        return Result.ok();
    }

    @Operation(summary = "自助修改个人资料")
    @PutMapping("/profile")
    public Result<Void> profile(@Valid @RequestBody ProfileUpdateDTO dto) {
        authService.updateProfile(dto);
        return Result.ok();
    }
}
