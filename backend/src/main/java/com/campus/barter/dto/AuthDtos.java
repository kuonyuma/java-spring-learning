package com.campus.barter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "学号不能为空")
            @Size(min = 4, max = 32, message = "学号长度需在 4-32 位之间")
            String studentNo,

            @NotBlank(message = "昵称不能为空")
            @Size(min = 2, max = 30, message = "昵称长度需在 2-30 个字符之间")
            String nickname,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 40, message = "密码长度需在 6-40 位之间")
            String password,

            String phone,
            String contactInfo,
            String campus
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "账号/学号不能为空")
            String studentNo,

            @NotBlank(message = "密码不能为空")
            String password
    ) {
    }

    public record RefreshRequest(
            @NotBlank(message = "刷新令牌不能为空")
            String refreshToken
    ) {
    }

    public record LogoutRequest(
            String refreshToken
    ) {
    }

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            long expiresIn,
            UserDtos.UserProfileResponse user
    ) {
    }
}
