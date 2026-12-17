package com.campus.barter.dto;

import com.campus.barter.entity.Enums.ExchangeStatus;
import com.campus.barter.entity.Enums.LiableParty;
import com.campus.barter.entity.Enums.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class ExchangeDtos {

    private ExchangeDtos() {
    }

    public record CreateExchangeRequest(
            @NotNull(message = "目标物品不能为空")
            Long targetItemId,

            @NotNull(message = "请选择用于交换的本人闲置物品")
            Long offerItemId,

            @Size(max = 500, message = "初始留言最长 500 字")
            String message
    ) {
    }

    public record SendMessageRequest(
            @NotBlank(message = "留言内容不能为空")
            @Size(max = 1000, message = "留言内容最长 1000 字")
            String content
    ) {
    }

    public record DecisionRequest(
            @Size(max = 255, message = "备注最长 255 字")
            String reason
    ) {
    }

    public record ScheduleMeetupRequest(
            @NotNull(message = "请选择约定见面时间")
            LocalDateTime meetupTime,

            @NotBlank(message = "请填写约定见面地点")
            @Size(max = 200, message = "见面地点最长 200 字")
            String meetupLocation,

            @Size(max = 255, message = "履约备注最长 255 字")
            String meetupNote
    ) {
    }

    public record VerifyCodeRequest(
            @NotBlank(message = "请输入 6 位核销码")
            @Size(min = 4, max = 12, message = "核销码格式不正确")
            String verifyCode
    ) {
    }

    public record DisputeRequest(
            @NotBlank(message = "请说明申请纠纷仲裁的原因")
            @Size(max = 500, message = "原因最长 500 字")
            String reason
    ) {
    }

    public record ExchangeMessageResponse(
            Long id,
            Long orderId,
            Long senderId,
            String senderNickname,
            String senderAvatar,
            String content,
            MessageType msgType,
            LocalDateTime createdAt
    ) {
    }

    public record OrderItemBrief(
            Long id,
            String title,
            String coverImage,
            String categoryName,
            String conditionLabel,
            String status
    ) {
    }

    public record ExchangeOrderResponse(
            Long id,
            String orderNo,
            ExchangeStatus status,
            String statusLabel,
            UserDtos.PublicUserResponse initiator,
            UserDtos.PublicUserResponse recipient,
            OrderItemBrief offerItem,
            OrderItemBrief targetItem,
            String initialMessage,
            Boolean initiatorConfirmed,
            Boolean recipientConfirmed,
            LocalDateTime meetupTime,
            String meetupLocation,
            String meetupNote,
            String verifyCode,
            Boolean codeVerified,
            LocalDateTime codeVerifiedAt,
            String cancelReason,
            Boolean disputeFlag,
            String disputeReason,
            String arbitrationResult,
            LiableParty liableParty,
            Boolean creditSettled,
            Boolean myReviewed,
            Boolean otherReviewed,
            LocalDateTime completedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record ExchangeDetailResponse(
            ExchangeOrderResponse order,
            List<ExchangeMessageResponse> messages,
            List<ReviewCreditDtos.ReviewResponse> reviews,
            String myRole,
            String initiatorContact,
            String recipientContact
    ) {
    }
}
