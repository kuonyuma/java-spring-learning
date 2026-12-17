package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.dto.AuthDtos.*;
import com.campus.barter.dto.UserDtos.UserProfileResponse;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.service.AuthService;
import com.campus.barter.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "01 认证与会话")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @Operation(summary = "学生注册（学号唯一校验）")
    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("注册成功", authService.register(request));
    }

    @Operation(summary = "账号密码登录（签发 JWT 与刷新令牌）")
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    @Operation(summary = "JWT 免密续期（刷新令牌换取新令牌）")
    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok("续期成功", authService.refresh(request));
    }

    @Operation(summary = "退出登录（注销当前令牌）")
    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) LogoutRequest request
    ) {
        authService.logout(authHeader, request);
        return ApiResponse.okMessage("已安全退出登录");
    }

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me() {
        return ApiResponse.ok(userService.getProfile(SecurityUtils.requireCurrentUserId()));
    }
}
