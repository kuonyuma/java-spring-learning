package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ReviewCreditDtos.ReviewResponse;
import com.campus.barter.dto.UserDtos.*;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.service.ReviewService;
import com.campus.barter.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "02 个人资料与学号认证")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ReviewService reviewService;

    public UserController(UserService userService, ReviewService reviewService) {
        this.userService = userService;
        this.reviewService = reviewService;
    }

    @Operation(summary = "查看个人资料")
    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> getMe() {
        return ApiResponse.ok(userService.getProfile(SecurityUtils.requireCurrentUserId()));
    }

    @Operation(summary = "更新个人资料（昵称、头像、联系方式等）")
    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("资料已更新", userService.updateProfile(SecurityUtils.requireCurrentUserId(), request));
    }

    @Operation(summary = "修改登录密码")
    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.requireCurrentUserId(), request);
        return ApiResponse.okMessage("密码修改成功");
    }

    @Operation(summary = "提交学号实名认证材料")
    @PostMapping("/me/certification")
    public ApiResponse<UserProfileResponse> submitCertification(@Valid @RequestBody SubmitCertRequest request) {
        return ApiResponse.ok("认证材料已提交，等待管理员审核",
                userService.submitCertification(SecurityUtils.requireCurrentUserId(), request));
    }

    @Operation(summary = "查看用户公开名片与信用信息")
    @GetMapping("/{id}/public")
    public ApiResponse<PublicUserResponse> getPublicProfile(@PathVariable Long id) {
        return ApiResponse.ok(userService.getPublicProfile(id));
    }

    @Operation(summary = "查看用户收到的公开评价列表")
    @GetMapping("/{id}/reviews")
    public ApiResponse<PageResult<ReviewResponse>> getUserReviews(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(reviewService.listUserReceivedReviews(id, page, size));
    }
}
