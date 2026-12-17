package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.common.CreditLevelUtils;
import com.campus.barter.common.CreditLevelUtils.CreditLevelInfo;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ReportNotificationDtos.*;
import com.campus.barter.dto.ReviewCreditDtos.CreditLogResponse;
import com.campus.barter.dto.ReviewCreditDtos.CreditOverviewResponse;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.service.CreditService;
import com.campus.barter.service.NotificationService;
import com.campus.barter.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "07 信用中心、站内通知与举报")
@RestController
public class CreditNotificationReportController {

    private final CreditService creditService;
    private final NotificationService notificationService;
    private final ReportService reportService;

    public CreditNotificationReportController(
            CreditService creditService,
            NotificationService notificationService,
            ReportService reportService
    ) {
        this.creditService = creditService;
        this.notificationService = notificationService;
        this.reportService = reportService;
    }

    // ---- 信用体系 ----

    @Operation(summary = "查看我的信用分与等级概览")
    @GetMapping("/api/credit/overview")
    public ApiResponse<CreditOverviewResponse> creditOverview() {
        return ApiResponse.ok(creditService.getOverview(SecurityUtils.requireCurrentUserId()));
    }

    @Operation(summary = "分页查看我的信用流水")
    @GetMapping("/api/credit/logs")
    public ApiResponse<PageResult<CreditLogResponse>> creditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ApiResponse.ok(creditService.getCreditLogs(SecurityUtils.requireCurrentUserId(), page, size));
    }

    @Operation(summary = "查看信用等级与权益说明（P2）")
    @GetMapping("/api/credit/levels")
    public ApiResponse<List<CreditLevelInfo>> creditLevels() {
        return ApiResponse.ok(CreditLevelUtils.ALL_LEVELS);
    }

    // ---- 消息通知 ----

    @Operation(summary = "分页查看站内消息通知")
    @GetMapping("/api/notifications")
    public ApiResponse<PageResult<NotificationResponse>> notifications(
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ApiResponse.ok(notificationService.listMyNotifications(
                SecurityUtils.requireCurrentUserId(), unreadOnly, page, size
        ));
    }

    @Operation(summary = "获取未读通知数")
    @GetMapping("/api/notifications/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", notificationService.unreadCount(SecurityUtils.requireCurrentUserId())));
    }

    @Operation(summary = "标记单条通知为已读")
    @PutMapping("/api/notifications/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(SecurityUtils.requireCurrentUserId(), id);
        return ApiResponse.okMessage("已标为已读");
    }

    @Operation(summary = "全部标为已读")
    @PutMapping("/api/notifications/read-all")
    public ApiResponse<Map<String, Integer>> markAllRead() {
        int updated = notificationService.markAllRead(SecurityUtils.requireCurrentUserId());
        return ApiResponse.ok("已全部标为已读", Map.of("updated", updated));
    }

    // ---- 举报 ----

    @Operation(summary = "提交违规举报（物品/用户/评价）")
    @PostMapping("/api/reports")
    public ApiResponse<ReportResponse> createReport(@Valid @RequestBody CreateReportRequest request) {
        return ApiResponse.ok("举报已提交，管理员将尽快核实处理",
                reportService.createReport(SecurityUtils.requireCurrentUserId(), request));
    }

    @Operation(summary = "查看我提交的举报记录与处置结果")
    @GetMapping("/api/reports/my")
    public ApiResponse<PageResult<ReportResponse>> listMyReports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(reportService.listMyReports(SecurityUtils.requireCurrentUserId(), page, size));
    }
}
