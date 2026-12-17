package com.campus.barter.dto;

import com.campus.barter.entity.Enums.ConditionLevel;
import com.campus.barter.entity.Enums.ItemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class ItemDtos {

    private ItemDtos() {
    }

    public record TagResponse(
            Long id,
            String name,
            Long categoryId,
            Integer sortOrder,
            Boolean enabled
    ) {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String icon,
            Integer sortOrder,
            Boolean enabled
    ) {
    }

    public record SaveItemRequest(
            @NotBlank(message = "物品标题不能为空")
            @Size(min = 2, max = 120, message = "物品标题长度需在 2-120 字之间")
            String title,

            @NotNull(message = "请选择物品分类")
            Long categoryId,

            @NotNull(message = "请选择物品成色")
            ConditionLevel conditionLevel,

            @NotBlank(message = "物品描述不能为空")
            @Size(min = 5, max = 2000, message = "物品描述长度需在 5-2000 字之间")
            String description,

            @NotBlank(message = "请填写期望换取的物品说明")
            @Size(max = 255, message = "期望换取说明最长 255 字")
            String desiredDesc,

            @NotEmpty(message = "请至少上传一张物品图片")
            @Size(max = 6, message = "最多上传 6 张图片")
            List<String> images,

            List<Long> ownTagIds,
            List<Long> desiredTagIds,
            List<String> customOwnTags,
            List<String> customDesiredTags
    ) {
    }

    public record ItemSummaryResponse(
            Long id,
            String title,
            Long categoryId,
            String categoryName,
            ConditionLevel conditionLevel,
            String conditionLabel,
            String coverImage,
            List<String> images,
            String desiredDesc,
            ItemStatus status,
            String statusLabel,
            String auditRemark,
            Integer viewCount,
            Integer favoriteCount,
            Boolean favorited,
            List<TagResponse> ownTags,
            List<TagResponse> desiredTags,
            UserDtos.PublicUserResponse owner,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record ItemDetailResponse(
            Long id,
            String title,
            Long categoryId,
            String categoryName,
            ConditionLevel conditionLevel,
            String conditionLabel,
            String description,
            String desiredDesc,
            List<String> images,
            ItemStatus status,
            String statusLabel,
            String auditRemark,
            Integer viewCount,
            Integer favoriteCount,
            Boolean favorited,
            List<TagResponse> ownTags,
            List<TagResponse> desiredTags,
            UserDtos.PublicUserResponse owner,
            String ownerContactInfo,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record MatchRecommendationItem(
            ItemSummaryResponse item,
            int matchScore,
            boolean bidirectional,
            List<String> forwardMatchedTags,
            List<String> reverseMatchedTags,
            Long suggestedOfferItemId,
            String suggestedOfferItemTitle,
            String reason
    ) {
    }

    public record MatchRecommendationResponse(
            boolean fallbackMode,
            String summaryTip,
            List<String> myDesiredTagNames,
            List<String> myOwnTagNames,
            List<MatchRecommendationItem> recommendations
    ) {
    }
}
