package com.campus.barter.dto;

import com.campus.barter.common.CreditLevelUtils.CreditLevelInfo;
import com.campus.barter.entity.Enums.CertStatus;
import com.campus.barter.entity.Enums.Role;
import com.campus.barter.entity.Enums.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserProfileResponse(
            Long id,
            String studentNo,
            String nickname,
            String avatar,
            String phone,
            String contactInfo,
            String campus,
            String bio,
            Role role,
            UserStatus status,
            String disableReason,
            CertStatus certStatus,
            String certStatusLabel,
            String realName,
            String college,
            String certImage,
            String certRejectReason,
            Integer creditScore,
            CreditLevelInfo creditLevel,
            Integer completedExchanges,
            LocalDateTime createdAt
    ) {
    }

    public record PublicUserResponse(
            Long id,
            String nickname,
            String avatar,
            String campus,
            String bio,
            CertStatus certStatus,
            String certStatusLabel,
            Integer creditScore,
            CreditLevelInfo creditLevel,
            Integer completedExchanges,
            LocalDateTime createdAt
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "昵称不能为空")
            @Size(min = 2, max = 30, message = "昵称长度需在 2-30 个字符之间")
            String nickname,
            String avatar,
            @Size(max = 32, message = "手机号最长 32 位")
            String phone,
            @Size(max = 120, message = "联系方式最长 120 字")
            String contactInfo,
            @Size(max = 64, message = "校区信息最长 64 字")
            String campus,
            @Size(max = 255, message = "个人简介最长 255 字")
            String bio
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "原密码不能为空")
            String oldPassword,
            @NotBlank(message = "新密码不能为空")
            @Size(min = 6, max = 40, message = "新密码长度需在 6-40 位之间")
            String newPassword
    ) {
    }

    public record SubmitCertRequest(
            @NotBlank(message = "真实姓名不能为空")
            @Size(max = 50, message = "姓名最长 50 字")
            String realName,
            @NotBlank(message = "所在院系不能为空")
            @Size(max = 80, message = "院系最长 80 字")
            String college,
            @NotBlank(message = "请上传校园卡/学生证照片")
            String certImage
    ) {
    }
}
