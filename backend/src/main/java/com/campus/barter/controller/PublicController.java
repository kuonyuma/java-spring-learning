package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.dto.AdminDtos.AnnouncementResponse;
import com.campus.barter.dto.AdminDtos.BannerResponse;
import com.campus.barter.dto.ItemDtos.CategoryResponse;
import com.campus.barter.dto.ItemDtos.TagResponse;
import com.campus.barter.service.CategoryTagService;
import com.campus.barter.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "04 公开基础数据")
@RestController
public class PublicController {

    private final CategoryTagService categoryTagService;
    private final SystemConfigService configService;

    public PublicController(CategoryTagService categoryTagService, SystemConfigService configService) {
        this.categoryTagService = categoryTagService;
        this.configService = configService;
    }

    @Operation(summary = "获取启用的物品分类列表")
    @GetMapping("/api/categories")
    public ApiResponse<List<CategoryResponse>> listCategories() {
        return ApiResponse.ok(categoryTagService.listEnabledCategories());
    }

    @Operation(summary = "获取启用的物品/期望标签列表")
    @GetMapping("/api/tags")
    public ApiResponse<List<TagResponse>> listTags(@RequestParam(required = false) Long categoryId) {
        return ApiResponse.ok(categoryTagService.listEnabledTags(categoryId));
    }

    @Operation(summary = "获取首页轮播图列表")
    @GetMapping("/api/public/banners")
    public ApiResponse<List<BannerResponse>> listBanners() {
        return ApiResponse.ok(configService.listEnabledBanners());
    }

    @Operation(summary = "获取平台公告列表")
    @GetMapping("/api/public/announcements")
    public ApiResponse<List<AnnouncementResponse>> listAnnouncements() {
        return ApiResponse.ok(configService.listEnabledAnnouncements());
    }
}
