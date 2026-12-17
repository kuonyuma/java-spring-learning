package com.campus.barter.dto;

import com.campus.barter.entity.Enums.LiableParty;
import com.campus.barter.entity.Enums.ReportStatus;
import com.campus.barter.entity.Enums.ReviewStatus;
import com.campus.barter.entity.Enums.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "账号状态不能为空")
            UserStatus status,
            @Size(max = 255, message = "原因最长 255 字")
            String reason
    ) {
    }

    public record CertAuditRequest(
            @NotNull(message = "请选择审核结果")
            Boolean approved,
            @Size(max = 255, message = "驳回原因最长 255 字")
            String rejectReason
    ) {
    }

    public record AdjustCreditRequest(
            @NotNull(message = "调整分值不能为空")
            Integer delta,
            @NotBlank(message = "必须填写信用分调整原因")
            @Size(max = 255, message = "原因最长 255 字")
            String reason
    ) {
    }

    public record SaveCategoryRequest(
            @NotBlank(message = "分类名称不能为空")
            @Size(max = 50, message = "分类名称最长 50 字")
            String name,
            String icon,
            Integer sortOrder,
            Boolean enabled
    ) {
    }

    public record SaveTagRequest(
            @NotBlank(message = "标签名称不能为空")
            @Size(max = 50, message = "标签名称最长 50 字")
            String name,
            Long categoryId,
            Integer sortOrder,
            Boolean enabled
    ) {
    }

    public record ItemAuditRequest(
            @NotNull(message = "请选择审核结果")
            Boolean approved,
            @Size(max = 255, message = "审核备注最长 255 字")
            String remark
    ) {
    }

    public record ForceOffShelfRequest(
            @NotBlank(message = "请填写强制下架原因")
            @Size(max = 255, message = "原因最长 255 字")
            String reason
    ) {
    }

    public record ArbitrateOrderRequest(
            @NotNull(message = "请选择责任方")
            LiableParty liableParty,
            Integer creditPenalty,
            Boolean forceOffShelfLiableItem,
            @NotBlank(message = "请填写仲裁处理意见")
            @Size(max = 500, message = "仲裁意见最长 500 字")
            String arbitrationResult
    ) {
    }

    public record ReviewAuditRequest(
            @NotNull(message = "请选择评价状态")
            ReviewStatus status,
            @Size(max = 255, message = "审核备注最长 255 字")
            String auditRemark
    ) {
    }

    public record HandleReportRequest(
            @NotNull(message = "请选择处理状态")
            ReportStatus status,
            String handleAction,
            Integer creditPenalty,
            @NotBlank(message = "请填写处置结果反馈")
            @Size(max = 500, message = "处置结果最长 500 字")
            String handleResult
    ) {
    }

    public record SaveBannerRequest(
            @NotBlank(message = "轮播图标题不能为空")
            @Size(max = 100)
            String title,
            @Size(max = 200)
            String subtitle,
            @NotBlank(message = "图片地址不能为空")
            String imageUrl,
            String linkUrl,
            Integer sortOrder,
            Boolean enabled
    ) {
    }

    public record SaveAnnouncementRequest(
            @NotBlank(message = "公告标题不能为空")
            @Size(max = 120)
            String title,
            @NotBlank(message = "公告内容不能为空")
            String content,
            Boolean pinned,
            Boolean enabled
    ) {
    }

    public record UpdateConfigsRequest(
            @NotNull(message = "配置项不能为空")
            Map<String, String> configs
    ) {
    }

    public record BannerResponse(
            Long id,
            String title,
            String subtitle,
            String imageUrl,
            String linkUrl,
            Integer sortOrder,
            Boolean enabled,
            LocalDateTime createdAt
    ) {
    }

    public record AnnouncementResponse(
            Long id,
            String title,
            String content,
            Boolean pinned,
            Boolean enabled,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record SystemConfigResponse(
            String configKey,
            String configValue,
            String label,
            String description,
            LocalDateTime updatedAt
    ) {
    }

    public record CategoryStatItem(
            String categoryName,
            long itemCount,
            long completedExchangeCount
    ) {
    }

    public record DailyTrendPoint(
            String date,
            long newUsers,
            long newOrders,
            long completedOrders
    ) {
    }

    public record NameValueStat(
            String name,
            long value
    ) {
    }

    public record DashboardStatsResponse(
            long totalStudents,
            long totalItems,
            long onShelfItems,
            long totalOrders,
            long completedOrders,
            double exchangeSuccessRate,
            long pendingItemAudits,
            long pendingCertAudits,
            long pendingReports,
            long disputedOrders,
            List<NameValueStat> orderStatusDistribution,
            List<CategoryStatItem> hotCategories,
            List<DailyTrendPoint> growthTrends,
            List<NameValueStat> creditLevelDistribution
    ) {
    }
}
