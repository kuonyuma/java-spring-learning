package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ItemDtos.*;
import com.campus.barter.entity.Enums.ConditionLevel;
import com.campus.barter.entity.Enums.ItemStatus;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.service.ItemService;
import com.campus.barter.service.MatchingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "05 物品管理、广场与双向匹配")
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final MatchingService matchingService;

    public ItemController(ItemService itemService, MatchingService matchingService) {
        this.itemService = itemService;
        this.matchingService = matchingService;
    }

    @Operation(summary = "物品广场分页检索（分类、成色、标签、关键词、排序）")
    @GetMapping
    public ApiResponse<PageResult<ItemSummaryResponse>> searchPlaza(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) ConditionLevel conditionLevel,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(itemService.searchPlaza(
                categoryId, conditionLevel, tagId, keyword, sort, page, size, SecurityUtils.currentUserIdOrNull()
        ));
    }

    @Operation(summary = "双向标签匹配推荐（核心亮点）")
    @GetMapping("/recommendations")
    public ApiResponse<MatchRecommendationResponse> recommendations(
            @RequestParam(defaultValue = "12") int limit
    ) {
        return ApiResponse.ok(matchingService.recommendForUser(SecurityUtils.requireCurrentUserId(), limit));
    }

    @Operation(summary = "查看我的发布列表")
    @GetMapping("/my")
    public ApiResponse<PageResult<ItemSummaryResponse>> listMyItems(
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(itemService.listMyItems(SecurityUtils.requireCurrentUserId(), status, page, size));
    }

    @Operation(summary = "获取我当前可发起交换的在架物品")
    @GetMapping("/my/tradable")
    public ApiResponse<List<ItemSummaryResponse>> listMyTradable() {
        return ApiResponse.ok(itemService.listMyTradableItems(SecurityUtils.requireCurrentUserId()));
    }

    @Operation(summary = "查看我的收藏列表")
    @GetMapping("/favorites")
    public ApiResponse<PageResult<ItemSummaryResponse>> listMyFavorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(itemService.listMyFavorites(SecurityUtils.requireCurrentUserId(), page, size));
    }

    @Operation(summary = "查看物品详情")
    @GetMapping("/{id}")
    public ApiResponse<ItemDetailResponse> getDetail(@PathVariable Long id) {
        return ApiResponse.ok(itemService.getDetail(id, SecurityUtils.currentUserIdOrNull()));
    }

    @Operation(summary = "发布物品（含敏感词校验）")
    @PostMapping
    public ApiResponse<ItemDetailResponse> publish(@Valid @RequestBody SaveItemRequest request) {
        ItemDetailResponse detail = itemService.publishItem(SecurityUtils.requireCurrentUserId(), request);
        String msg = detail.status() == ItemStatus.PENDING_REVIEW
                ? "物品已提交，因触发审核规则正等待管理员审核"
                : "物品发布成功，已在广场上架";
        return ApiResponse.ok(msg, detail);
    }

    @Operation(summary = "编辑物品")
    @PutMapping("/{id}")
    public ApiResponse<ItemDetailResponse> update(@PathVariable Long id, @Valid @RequestBody SaveItemRequest request) {
        ItemDetailResponse detail = itemService.updateItem(SecurityUtils.requireCurrentUserId(), id, request);
        String msg = detail.status() == ItemStatus.PENDING_REVIEW
                ? "修改已保存，已进入人工审核队列"
                : "修改已保存";
        return ApiResponse.ok(msg, detail);
    }

    @Operation(summary = "上下架切换")
    @PatchMapping("/{id}/shelf")
    public ApiResponse<ItemSummaryResponse> toggleShelf(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean onShelf = Boolean.TRUE.equals(body.get("onShelf"));
        return ApiResponse.ok(onShelf ? "已重新上架" : "已下架",
                itemService.updateShelfStatus(SecurityUtils.requireCurrentUserId(), id, onShelf));
    }

    @Operation(summary = "删除物品")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        itemService.deleteItem(SecurityUtils.requireCurrentUserId(), id);
        return ApiResponse.okMessage("物品已删除");
    }

    @Operation(summary = "收藏物品")
    @PostMapping("/{id}/favorite")
    public ApiResponse<Void> favorite(@PathVariable Long id) {
        itemService.favoriteItem(SecurityUtils.requireCurrentUserId(), id);
        return ApiResponse.okMessage("收藏成功");
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{id}/favorite")
    public ApiResponse<Void> unfavorite(@PathVariable Long id) {
        itemService.unfavoriteItem(SecurityUtils.requireCurrentUserId(), id);
        return ApiResponse.okMessage("已取消收藏");
    }
}
