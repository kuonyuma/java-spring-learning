package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ExchangeDtos.*;
import com.campus.barter.dto.ReviewCreditDtos.CreateReviewRequest;
import com.campus.barter.dto.ReviewCreditDtos.ReviewResponse;
import com.campus.barter.entity.Enums.ExchangeStatus;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.security.UserPrincipal;
import com.campus.barter.service.ExchangeService;
import com.campus.barter.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "06 交换流程与双向互评")
@RestController
@RequestMapping("/api/exchanges")
public class ExchangeController {

    private final ExchangeService exchangeService;
    private final ReviewService reviewService;

    public ExchangeController(ExchangeService exchangeService, ReviewService reviewService) {
        this.exchangeService = exchangeService;
        this.reviewService = reviewService;
    }

    @Operation(summary = "发起交换意向（UC-02）")
    @PostMapping
    public ApiResponse<ExchangeDetailResponse> create(@Valid @RequestBody CreateExchangeRequest request) {
        return ApiResponse.ok("交换意向已发出", exchangeService.createOrder(SecurityUtils.requireCurrentUserId(), request));
    }

    @Operation(summary = "查看我的交换列表（按角色和状态筛选）")
    @GetMapping("/my")
    public ApiResponse<PageResult<ExchangeOrderResponse>> listMy(
            @RequestParam(defaultValue = "ALL") String role,
            @RequestParam(required = false) ExchangeStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(exchangeService.listMyOrders(SecurityUtils.requireCurrentUserId(), role, status, page, size));
    }

    @Operation(summary = "查看交换单详情、协商留言与互评记录")
    @GetMapping("/{id}")
    public ApiResponse<ExchangeDetailResponse> detail(@PathVariable Long id) {
        UserPrincipal principal = SecurityUtils.requireCurrentUser();
        return ApiResponse.ok(exchangeService.getOrderDetail(id, principal.getId(), principal.isAdmin()));
    }

    @Operation(summary = "发送协商留言（UC-03）")
    @PostMapping("/{id}/messages")
    public ApiResponse<ExchangeMessageResponse> sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendMessageRequest request
    ) {
        return ApiResponse.ok(exchangeService.sendMessage(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "接收方接受交换意向（意向中 -> 已接受，锁定双方物品）")
    @PostMapping("/{id}/accept")
    public ApiResponse<ExchangeDetailResponse> accept(
            @PathVariable Long id,
            @RequestBody(required = false) DecisionRequest request
    ) {
        return ApiResponse.ok("已接受交换意向，双方物品已锁定",
                exchangeService.acceptOrder(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "接收方拒绝交换意向")
    @PostMapping("/{id}/reject")
    public ApiResponse<ExchangeDetailResponse> reject(
            @PathVariable Long id,
            @RequestBody(required = false) DecisionRequest request
    ) {
        return ApiResponse.ok("已拒绝该交换意向",
                exchangeService.rejectOrder(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "撤销/取消交换订单")
    @PostMapping("/{id}/cancel")
    public ApiResponse<ExchangeDetailResponse> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) DecisionRequest request
    ) {
        return ApiResponse.ok("订单已取消",
                exchangeService.cancelOrder(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "确认交换条款（双方均确认后进入「双方确认」）")
    @PostMapping("/{id}/confirm")
    public ApiResponse<ExchangeDetailResponse> confirmTerms(@PathVariable Long id) {
        return ApiResponse.ok("确认成功",
                exchangeService.confirmTerms(SecurityUtils.requireCurrentUserId(), id));
    }

    @Operation(summary = "约定线下履约时间与地点（双方确认 -> 待履约，生成 6 位核销码）")
    @PostMapping("/{id}/meetup")
    public ApiResponse<ExchangeDetailResponse> scheduleMeetup(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleMeetupRequest request
    ) {
        return ApiResponse.ok("线下履约时间地点已确认，已生成 6 位核销码",
                exchangeService.scheduleMeetup(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "发起方输入线下核销码验证（UC-04）")
    @PostMapping("/{id}/verify-code")
    public ApiResponse<ExchangeDetailResponse> verifyCode(
            @PathVariable Long id,
            @Valid @RequestBody VerifyCodeRequest request
    ) {
        return ApiResponse.ok("核销码校验通过，请等待对方确认交换完成",
                exchangeService.verifyMeetupCode(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "接收方确认交换完成（待履约 -> 已完成，物品置为已交换）")
    @PostMapping("/{id}/complete")
    public ApiResponse<ExchangeDetailResponse> complete(@PathVariable Long id) {
        return ApiResponse.ok("交换已完成，双方可前往互评",
                exchangeService.confirmComplete(SecurityUtils.requireCurrentUserId(), id));
    }

    @Operation(summary = "申请平台纠纷仲裁")
    @PostMapping("/{id}/dispute")
    public ApiResponse<ExchangeDetailResponse> dispute(
            @PathVariable Long id,
            @Valid @RequestBody DisputeRequest request
    ) {
        return ApiResponse.ok("纠纷仲裁申请已提交，等待管理员介入处理",
                exchangeService.raiseDispute(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "提交双向互评（UC-05：双方均评价后自动结算信用分）")
    @PostMapping("/{id}/reviews")
    public ApiResponse<ReviewResponse> submitReview(
            @PathVariable Long id,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        return ApiResponse.ok("评价提交成功",
                reviewService.submitReview(SecurityUtils.requireCurrentUserId(), id, request));
    }
}
