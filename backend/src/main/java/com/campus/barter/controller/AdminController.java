package com.campus.barter.controller;

import com.campus.barter.common.ApiResponse;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.AdminDtos.*;
import com.campus.barter.dto.ExchangeDtos.ExchangeDetailResponse;
import com.campus.barter.dto.ExchangeDtos.ExchangeOrderResponse;
import com.campus.barter.dto.ItemDtos.CategoryResponse;
import com.campus.barter.dto.ItemDtos.ItemSummaryResponse;
import com.campus.barter.dto.ItemDtos.TagResponse;
import com.campus.barter.dto.ReportNotificationDtos.ReportResponse;
import com.campus.barter.dto.ReviewCreditDtos.ReviewResponse;
import com.campus.barter.dto.UserDtos.UserProfileResponse;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.security.SecurityUtils;
import com.campus.barter.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "08 管理端后台接口（ROLE_ADMIN）")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final CategoryTagService categoryTagService;
    private final ExchangeService exchangeService;
    private final StatsService statsService;
    private final SystemConfigService configService;

    public AdminController(
            AdminService adminService,
            CategoryTagService categoryTagService,
            ExchangeService exchangeService,
            StatsService statsService,
            SystemConfigService configService
    ) {
        this.adminService = adminService;
        this.categoryTagService = categoryTagService;
        this.exchangeService = exchangeService;
        this.statsService = statsService;
        this.configService = configService;
    }

    // ---- 11 数据统计看板 ----

    @Operation(summary = "ECharts 运营数据看板（交换成功率、热门品类、增长趋势、信用分布）")
    @GetMapping("/stats/dashboard")
    public ApiResponse<DashboardStatsResponse> dashboard(@RequestParam(defaultValue = "14") int days) {
        return ApiResponse.ok(statsService.getDashboardStats(days));
    }

    // ---- 07 用户管理 ----

    @Operation(summary = "分页搜索用户列表")
    @GetMapping("/users")
    public ApiResponse<PageResult<UserProfileResponse>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) CertStatus certStatus,
            @RequestParam(required = false) Role role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminService.listUsers(keyword, status, certStatus, role, page, size));
    }

    @Operation(summary = "启用或禁用用户账号")
    @PatchMapping("/users/{id}/status")
    public ApiResponse<UserProfileResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ApiResponse.ok("账号状态已更新",
                adminService.updateUserStatus(SecurityUtils.requireCurrentUserId(), id, request));
    }

    @Operation(summary = "审核学生学号认证材料")
    @PostMapping("/users/{id}/certification/audit")
    public ApiResponse<UserProfileResponse> auditCert(
            @PathVariable Long id,
            @Valid @RequestBody CertAuditRequest request
    ) {
        return ApiResponse.ok("学号认证审核完成", adminService.auditCertification(id, request));
    }

    @Operation(summary = "手动调整用户信用分并记录流水")
    @PostMapping("/users/{id}/credit/adjust")
    public ApiResponse<UserProfileResponse> adjustCredit(
            @PathVariable Long id,
            @Valid @RequestBody AdjustCreditRequest request
    ) {
        return ApiResponse.ok("信用分调整成功",
                adminService.adjustUserCredit(SecurityUtils.requireCurrentUserId(), id, request));
    }

    // ---- 08 内容管理（分类、标签、物品审核与下架）----

    @Operation(summary = "查询全部分类（含停用）")
    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> listAllCategories() {
        return ApiResponse.ok(categoryTagService.listAllCategories());
    }

    @Operation(summary = "新增分类")
    @PostMapping("/categories")
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody SaveCategoryRequest request) {
        return ApiResponse.ok("分类创建成功", categoryTagService.saveCategory(null, request));
    }

    @Operation(summary = "修改分类")
    @PutMapping("/categories/{id}")
    public ApiResponse<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody SaveCategoryRequest request
    ) {
        return ApiResponse.ok("分类修改成功", categoryTagService.saveCategory(id, request));
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        categoryTagService.deleteCategory(id);
        return ApiResponse.okMessage("分类已删除");
    }

    @Operation(summary = "查询全部标签（含停用）")
    @GetMapping("/tags")
    public ApiResponse<List<TagResponse>> listAllTags() {
        return ApiResponse.ok(categoryTagService.listAllTags());
    }

    @Operation(summary = "新增标签")
    @PostMapping("/tags")
    public ApiResponse<TagResponse> createTag(@Valid @RequestBody SaveTagRequest request) {
        return ApiResponse.ok("标签创建成功", categoryTagService.saveTag(null, request));
    }

    @Operation(summary = "修改标签")
    @PutMapping("/tags/{id}")
    public ApiResponse<TagResponse> updateTag(@PathVariable Long id, @Valid @RequestBody SaveTagRequest request) {
        return ApiResponse.ok("标签修改成功", categoryTagService.saveTag(id, request));
    }

    @Operation(summary = "删除标签")
    @DeleteMapping("/tags/{id}")
    public ApiResponse<Void> deleteTag(@PathVariable Long id) {
        categoryTagService.deleteTag(id);
        return ApiResponse.okMessage("标签已删除");
    }

    @Operation(summary = "管理端分页查询物品列表")
    @GetMapping("/items")
    public ApiResponse<PageResult<ItemSummaryResponse>> listItems(
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminService.listItems(status, categoryId, keyword, page, size));
    }

    @Operation(summary = "审核待审物品")
    @PostMapping("/items/{id}/audit")
    public ApiResponse<ItemSummaryResponse> auditItem(
            @PathVariable Long id,
            @Valid @RequestBody ItemAuditRequest request
    ) {
        return ApiResponse.ok("物品审核完成", adminService.auditItem(id, request));
    }

    @Operation(summary = "强制下架违规物品")
    @PostMapping("/items/{id}/force-off-shelf")
    public ApiResponse<ItemSummaryResponse> forceOffShelf(
            @PathVariable Long id,
            @Valid @RequestBody ForceOffShelfRequest request
    ) {
        return ApiResponse.ok("物品已强制下架", adminService.forceOffShelfItem(id, request));
    }

    // ---- 09 订单管理与纠纷仲裁 ----

    @Operation(summary = "管理端分页查询全部交换订单")
    @GetMapping("/orders")
    public ApiResponse<PageResult<ExchangeOrderResponse>> listOrders(
            @RequestParam(required = false) ExchangeStatus status,
            @RequestParam(defaultValue = "false") boolean disputeOnly,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminService.listOrders(status, disputeOnly, keyword, page, size));
    }

    @Operation(summary = "查看交换单全量详情与协商记录")
    @GetMapping("/orders/{id}")
    public ApiResponse<ExchangeDetailResponse> getOrderDetail(@PathVariable Long id) {
        return ApiResponse.ok(exchangeService.getOrderDetail(id, SecurityUtils.requireCurrentUserId(), true));
    }

    @Operation(summary = "纠纷仲裁（强制取消、释放物品、判定责任方与扣分）")
    @PostMapping("/orders/{id}/arbitrate")
    public ApiResponse<ExchangeOrderResponse> arbitrate(
            @PathVariable Long id,
            @Valid @RequestBody ArbitrateOrderRequest request
    ) {
        return ApiResponse.ok("纠纷仲裁已完成",
                adminService.arbitrateOrder(SecurityUtils.requireCurrentUserId(), id, request));
    }

    // ---- 10 评价与举报管理 ----

    @Operation(summary = "管理端分页查询评价列表")
    @GetMapping("/reviews")
    public ApiResponse<PageResult<ReviewResponse>> listReviews(
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminService.listReviews(status, keyword, page, size));
    }

    @Operation(summary = "评价审核（屏蔽/恢复违规评价）")
    @PatchMapping("/reviews/{id}/audit")
    public ApiResponse<ReviewResponse> auditReview(
            @PathVariable Long id,
            @Valid @RequestBody ReviewAuditRequest request
    ) {
        return ApiResponse.ok("评价状态已更新", adminService.auditReview(id, request));
    }

    @Operation(summary = "管理端分页查询举报列表")
    @GetMapping("/reports")
    public ApiResponse<PageResult<ReportResponse>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportTargetType targetType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminService.listReports(status, targetType, page, size));
    }

    @Operation(summary = "受理并处置举报")
    @PostMapping("/reports/{id}/handle")
    public ApiResponse<ReportResponse> handleReport(
            @PathVariable Long id,
            @Valid @RequestBody HandleReportRequest request
    ) {
        return ApiResponse.ok("举报处理完成",
                adminService.handleReport(SecurityUtils.requireCurrentUserId(), id, request));
    }

    // ---- 12 系统设置（轮播图、公告、积分与规则参数）----

    @Operation(summary = "查询全部轮播图")
    @GetMapping("/banners")
    public ApiResponse<List<BannerResponse>> listBanners() {
        return ApiResponse.ok(configService.listAllBanners());
    }

    @Operation(summary = "新增轮播图")
    @PostMapping("/banners")
    public ApiResponse<BannerResponse> createBanner(@Valid @RequestBody SaveBannerRequest request) {
        return ApiResponse.ok("轮播图创建成功", configService.saveBanner(null, request));
    }

    @Operation(summary = "更新轮播图")
    @PutMapping("/banners/{id}")
    public ApiResponse<BannerResponse> updateBanner(@PathVariable Long id, @Valid @RequestBody SaveBannerRequest request) {
        return ApiResponse.ok("轮播图已更新", configService.saveBanner(id, request));
    }

    @Operation(summary = "删除轮播图")
    @DeleteMapping("/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable Long id) {
        configService.deleteBanner(id);
        return ApiResponse.okMessage("轮播图已删除");
    }

    @Operation(summary = "查询全部平台公告")
    @GetMapping("/announcements")
    public ApiResponse<List<AnnouncementResponse>> listAnnouncements() {
        return ApiResponse.ok(configService.listAllAnnouncements());
    }

    @Operation(summary = "新增公告")
    @PostMapping("/announcements")
    public ApiResponse<AnnouncementResponse> createAnnouncement(@Valid @RequestBody SaveAnnouncementRequest request) {
        return ApiResponse.ok("公告发布成功", configService.saveAnnouncement(null, request));
    }

    @Operation(summary = "修改公告")
    @PutMapping("/announcements/{id}")
    public ApiResponse<AnnouncementResponse> updateAnnouncement(
            @PathVariable Long id,
            @Valid @RequestBody SaveAnnouncementRequest request
    ) {
        return ApiResponse.ok("公告已更新", configService.saveAnnouncement(id, request));
    }

    @Operation(summary = "删除公告")
    @DeleteMapping("/announcements/{id}")
    public ApiResponse<Void> deleteAnnouncement(@PathVariable Long id) {
        configService.deleteAnnouncement(id);
        return ApiResponse.okMessage("公告已删除");
    }

    @Operation(summary = "查看全部积分与平台规则参数")
    @GetMapping("/configs")
    public ApiResponse<List<SystemConfigResponse>> listConfigs() {
        return ApiResponse.ok(configService.listConfigs());
    }

    @Operation(summary = "批量更新积分与平台规则参数")
    @PutMapping("/configs")
    public ApiResponse<List<SystemConfigResponse>> updateConfigs(@Valid @RequestBody UpdateConfigsRequest request) {
        return ApiResponse.ok("系统参数已保存生效", configService.updateConfigs(request.configs()));
    }
}
