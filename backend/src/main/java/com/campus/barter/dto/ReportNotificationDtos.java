package com.campus.barter.dto;

import com.campus.barter.entity.Enums.NotificationType;
import com.campus.barter.entity.Enums.ReportStatus;
import com.campus.barter.entity.Enums.ReportTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ReportNotificationDtos {

    private ReportNotificationDtos() {
    }

    public record CreateReportRequest(
            @NotNull(message = "举报对象类型不能为空")
            ReportTargetType targetType,

            @NotNull(message = "举报对象编号不能为空")
            Long targetId,

            @NotBlank(message = "请选择举报分类")
            @Size(max = 50, message = "举报分类最长 50 字")
            String reasonCategory,

            @NotBlank(message = "请填写举报详情说明")
            @Size(max = 500, message = "举报说明最长 500 字")
            String description,

            String evidenceImage
    ) {
    }

    public record ReportResponse(
            Long id,
            Long reporterId,
            String reporterNickname,
            String reporterStudentNo,
            ReportTargetType targetType,
            String targetTypeLabel,
            Long targetId,
            String targetSummary,
            String reasonCategory,
            String description,
            String evidenceImage,
            ReportStatus status,
            String statusLabel,
            String handleAction,
            String handleResult,
            LocalDateTime handledAt,
            LocalDateTime createdAt
    ) {
    }

    public record NotificationResponse(
            Long id,
            NotificationType type,
            String title,
            String content,
            String refType,
            Long refId,
            Boolean isRead,
            LocalDateTime createdAt
    ) {
    }
}
