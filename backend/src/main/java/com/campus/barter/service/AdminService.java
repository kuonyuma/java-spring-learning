package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.AdminDtos.*;
import com.campus.barter.dto.ExchangeDtos.ExchangeOrderResponse;
import com.campus.barter.dto.ItemDtos.ItemSummaryResponse;
import com.campus.barter.dto.ReportNotificationDtos.ReportResponse;
import com.campus.barter.dto.ReviewCreditDtos.ReviewResponse;
import com.campus.barter.dto.UserDtos.UserProfileResponse;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.entity.*;
import com.campus.barter.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ExchangeOrderRepository orderRepository;
    private final ExchangeMessageRepository messageRepository;
    private final ExchangeReviewRepository reviewRepository;
    private final ReportRecordRepository reportRepository;
    private final UserService userService;
    private final ItemService itemService;
    private final ExchangeService exchangeService;
    private final CreditService creditService;
    private final NotificationService notificationService;
    private final ReportService reportService;
    private final SystemConfigService configService;

    public AdminService(
            UserRepository userRepository,
            ItemRepository itemRepository,
            ExchangeOrderRepository orderRepository,
            ExchangeMessageRepository messageRepository,
            ExchangeReviewRepository reviewRepository,
            ReportRecordRepository reportRepository,
            UserService userService,
            ItemService itemService,
            ExchangeService exchangeService,
            CreditService creditService,
            NotificationService notificationService,
            ReportService reportService,
            SystemConfigService configService
    ) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.orderRepository = orderRepository;
        this.messageRepository = messageRepository;
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.userService = userService;
        this.itemService = itemService;
        this.exchangeService = exchangeService;
        this.creditService = creditService;
        this.notificationService = notificationService;
        this.reportService = reportService;
        this.configService = configService;
    }

    // ---- 07 用户管理 ----

    public PageResult<UserProfileResponse> listUsers(
            String keyword, UserStatus status, CertStatus certStatus, Role role, int page, int size
    ) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Order.desc("createdAt")));
        Page<User> users = userRepository.searchUsers(keyword, status, certStatus, role, pageable);
        return PageResult.from(users.map(userService::toProfile));
    }

    @Transactional
    public UserProfileResponse updateUserStatus(Long adminId, Long targetUserId, UpdateUserStatusRequest req) {
        if (adminId.equals(targetUserId)) {
            throw new BusinessException("不能禁用当前管理员自己的账号");
        }
        User user = userService.getByIdOrThrow(targetUserId);
        if (user.getRole() == Role.ADMIN) {
            throw new BusinessException("不能禁用管理员账号");
        }
        user.setStatus(req.status());
        user.setDisableReason(req.status() == UserStatus.DISABLED
                ? (req.reason() == null || req.reason().isBlank() ? "违反平台规范被管理员禁用" : req.reason().trim())
                : null);
        user = userRepository.save(user);

        notificationService.send(
                targetUserId,
                NotificationType.SYSTEM,
                req.status() == UserStatus.DISABLED ? "账号已被禁用" : "账号已恢复启用",
                req.status() == UserStatus.DISABLED
                        ? "您的账号已被管理员禁用，原因：" + user.getDisableReason()
                        : "您的账号已由管理员解除禁用，可正常使用平台功能",
                "USER",
                targetUserId
        );
        return userService.toProfile(user);
    }

    @Transactional
    public UserProfileResponse auditCertification(Long targetUserId, CertAuditRequest req) {
        User user = userService.getByIdOrThrow(targetUserId);
        if (user.getCertStatus() != CertStatus.PENDING) {
            throw new BusinessException("该用户当前无待审核的学号认证申请");
        }
        if (Boolean.TRUE.equals(req.approved())) {
            user.setCertStatus(CertStatus.VERIFIED);
            user.setCertRejectReason(null);
            userRepository.save(user);

            int bonus = configService.getInt(SystemConfigService.KEY_CERT_BONUS, 5);
            if (bonus > 0) {
                creditService.adjustCredit(targetUserId, bonus, CreditChangeType.CERT_APPROVED,
                        "学号实名认证审核通过奖励", targetUserId, true);
            }
            notificationService.send(targetUserId, NotificationType.AUDIT, "学号认证审核通过",
                    "恭喜！您的学号实名认证已审核通过，已为您点亮校园认证标识并奖励信用分 +" + bonus, "USER", targetUserId);
        } else {
            String reason = (req.rejectReason() == null || req.rejectReason().isBlank())
                    ? "认证材料模糊或信息不符，请重新上传清晰校园卡照片"
                    : req.rejectReason().trim();
            user.setCertStatus(CertStatus.REJECTED);
            user.setCertRejectReason(reason);
            userRepository.save(user);

            notificationService.send(targetUserId, NotificationType.AUDIT, "学号认证未通过",
                    "您的学号认证申请被驳回，原因：" + reason + "，请修改后重新提交", "USER", targetUserId);
        }
        return userService.toProfile(userService.getByIdOrThrow(targetUserId));
    }

    @Transactional
    public UserProfileResponse adjustUserCredit(Long adminId, Long targetUserId, AdjustCreditRequest req) {
        if (req.delta() == 0) {
            throw new BusinessException("信用分调整值不能为 0");
        }
        creditService.adjustCredit(
                targetUserId,
                req.delta(),
                CreditChangeType.ADMIN_ADJUST,
                "管理员人工调整：" + req.reason().trim(),
                adminId,
                true
        );
        return userService.getProfile(targetUserId);
    }

    // ---- 08 内容管理（物品审核与强制下架）----

    @Transactional(readOnly = true)
    public PageResult<ItemSummaryResponse> listItems(ItemStatus status, Long categoryId, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<Item> items = itemRepository.adminSearchItems(status, categoryId, keyword, pageable);
        return PageResult.from(items.map(i -> itemService.toSummary(i, Set.of())));
    }

    @Transactional
    public ItemSummaryResponse auditItem(Long itemId, ItemAuditRequest req) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (item.getStatus() != ItemStatus.PENDING_REVIEW) {
            throw new BusinessException("仅「待审核」状态的物品可执行审核操作");
        }
        if (Boolean.TRUE.equals(req.approved())) {
            item.setStatus(ItemStatus.ON_SHELF);
            item.setAuditRemark(req.remark() == null || req.remark().isBlank() ? "审核通过" : req.remark().trim());
            itemRepository.save(item);
            notificationService.send(item.getOwner().getId(), NotificationType.AUDIT, "物品审核通过并上架",
                    "您的物品《" + item.getTitle() + "》已通过审核并在物品广场上架展示", "ITEM", itemId);
        } else {
            String remark = (req.remark() == null || req.remark().isBlank()) ? "内容不符合平台发布规范" : req.remark().trim();
            item.setStatus(ItemStatus.REJECTED);
            item.setAuditRemark(remark);
            itemRepository.save(item);
            notificationService.send(item.getOwner().getId(), NotificationType.AUDIT, "物品审核未通过",
                    "您的物品《" + item.getTitle() + "》审核被驳回，原因：" + remark, "ITEM", itemId);
        }
        return itemService.toSummary(item, Set.of());
    }

    @Transactional
    public ItemSummaryResponse forceOffShelfItem(Long itemId, ForceOffShelfRequest req) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (item.getStatus() == ItemStatus.EXCHANGED) {
            throw new BusinessException("已完成交换的物品无法强制下架");
        }
        if (item.getStatus() == ItemStatus.LOCKED) {
            throw new BusinessException("该物品当前处于交换锁定状态，请先通过「订单管理-纠纷仲裁」处置关联订单");
        }

        item.setStatus(ItemStatus.FORCE_OFF_SHELF);
        item.setAuditRemark("管理员强制下架：" + req.reason().trim());
        itemRepository.save(item);

        // 同步关闭涉及该物品的待处理意向单
        List<ExchangeOrder> pendingOrders = orderRepository.findByStatusAndInvolvingItem(ExchangeStatus.PENDING, itemId);
        for (ExchangeOrder o : pendingOrders) {
            o.setStatus(ExchangeStatus.CANCELLED);
            o.setCancelReason("涉及违规物品已被管理员强制下架，系统自动关闭意向单");
            orderRepository.save(o);
            notificationService.send(o.getInitiator().getId(), NotificationType.EXCHANGE, "交换意向已关闭",
                    "订单 " + o.getOrderNo() + " 因涉及物品被平台下架已自动关闭", "EXCHANGE", o.getId());
        }

        notificationService.send(item.getOwner().getId(), NotificationType.AUDIT, "物品被管理员强制下架",
                "您的物品《" + item.getTitle() + "》已被强制下架，原因：" + req.reason().trim(), "ITEM", itemId);
        return itemService.toSummary(item, Set.of());
    }

    // ---- 09 订单管理与纠纷仲裁 ----

    @Transactional(readOnly = true)
    public PageResult<ExchangeOrderResponse> listOrders(ExchangeStatus status, boolean disputeOnly, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ExchangeOrder> orders = orderRepository.adminSearchOrders(status, disputeOnly, keyword, pageable);
        return PageResult.from(orders.map(o -> exchangeService.toOrderResponse(o, null, true)));
    }

    @Transactional
    public ExchangeOrderResponse arbitrateOrder(Long adminId, Long orderId, ArbitrateOrderRequest req) {
        ExchangeOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new BusinessException(404, "交换订单不存在"));
        if (order.getStatus() == ExchangeStatus.COMPLETED
                || order.getStatus() == ExchangeStatus.REJECTED
                || order.getStatus() == ExchangeStatus.CANCELLED
                || order.getStatus() == ExchangeStatus.ARBITRATION_CANCELLED) {
            throw new BusinessException("该订单已处于终态（" + order.getStatus().getLabel() + "），无需再次仲裁");
        }

        boolean wasLocked = order.getStatus().isLockedPhase();
        order.setStatus(ExchangeStatus.ARBITRATION_CANCELLED);
        order.setDisputeFlag(true);
        order.setLiableParty(req.liableParty());
        order.setArbitrationResult(req.arbitrationResult().trim());
        order.setCancelReason("管理员纠纷仲裁强制取消：" + req.arbitrationResult().trim());
        orderRepository.save(order);

        if (wasLocked) {
            exchangeService.releaseItemsIfLocked(order);
        }

        User adminUser = userService.getByIdOrThrow(adminId);
        ExchangeMessage sysMsg = new ExchangeMessage();
        sysMsg.setOrderId(orderId);
        sysMsg.setSender(adminUser);
        sysMsg.setMsgType(MessageType.SYSTEM);
        sysMsg.setContent("【管理员仲裁结果】责任方：" + req.liableParty().getLabel() + "；处理意见：" + req.arbitrationResult().trim());
        messageRepository.save(sysMsg);

        int defaultPenalty = Math.abs(configService.getInt(SystemConfigService.KEY_DISPUTE_PENALTY, -15));
        int penalty = req.creditPenalty() != null ? Math.abs(req.creditPenalty()) : defaultPenalty;

        if (req.liableParty() == LiableParty.INITIATOR || req.liableParty() == LiableParty.RECIPIENT) {
            Long liableUserId = req.liableParty() == LiableParty.INITIATOR
                    ? order.getInitiator().getId()
                    : order.getRecipient().getId();
            if (penalty > 0) {
                creditService.adjustCredit(
                        liableUserId,
                        -penalty,
                        CreditChangeType.DISPUTE_PENALTY,
                        "订单 " + order.getOrderNo() + " 纠纷仲裁判定责任扣分：" + req.arbitrationResult().trim(),
                        orderId,
                        true
                );
            }
            if (Boolean.TRUE.equals(req.forceOffShelfLiableItem())) {
                Item liableItem = req.liableParty() == LiableParty.INITIATOR ? order.getOfferItem() : order.getTargetItem();
                liableItem.setStatus(ItemStatus.FORCE_OFF_SHELF);
                liableItem.setAuditRemark("订单纠纷仲裁责任方物品强制下架");
                itemRepository.save(liableItem);
            }
        }

        String notice = "订单 " + order.getOrderNo() + " 已由管理员完成纠纷仲裁（责任判定："
                + req.liableParty().getLabel() + "）：" + req.arbitrationResult().trim();
        notificationService.send(order.getInitiator().getId(), NotificationType.EXCHANGE, "订单纠纷仲裁完成", notice, "EXCHANGE", orderId);
        notificationService.send(order.getRecipient().getId(), NotificationType.EXCHANGE, "订单纠纷仲裁完成", notice, "EXCHANGE", orderId);

        return exchangeService.toOrderResponse(order, null, true);
    }

    // ---- 10 评价审核与举报处理 ----

    @Transactional(readOnly = true)
    public PageResult<ReviewResponse> listReviews(ReviewStatus status, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ExchangeReview> reviews = reviewRepository.adminSearchReviews(status, keyword, pageable);
        return PageResult.from(reviews.map(ReviewService::toReviewResponse));
    }

    @Transactional
    public ReviewResponse auditReview(Long reviewId, ReviewAuditRequest req) {
        ExchangeReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(404, "评价记录不存在"));
        review.setStatus(req.status());
        review.setAuditRemark(req.auditRemark() == null ? null : req.auditRemark().trim());
        reviewRepository.save(review);

        if (req.status() == ReviewStatus.HIDDEN) {
            notificationService.send(
                    review.getReviewer().getId(),
                    NotificationType.AUDIT,
                    "您的评价因违规已被屏蔽",
                    "您对订单 #" + review.getOrderId() + " 发表的评价已被管理员屏蔽"
                            + (review.getAuditRemark() != null && !review.getAuditRemark().isBlank() ? "，原因：" + review.getAuditRemark() : ""),
                    "EXCHANGE",
                    review.getOrderId()
            );
        }
        return ReviewService.toReviewResponse(review);
    }

    @Transactional(readOnly = true)
    public PageResult<ReportResponse> listReports(ReportStatus status, ReportTargetType targetType, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ReportRecord> reports = reportRepository.adminSearchReports(status, targetType, pageable);
        return PageResult.from(reports.map(reportService::toResponse));
    }

    @Transactional
    public ReportResponse handleReport(Long adminId, Long reportId, HandleReportRequest req) {
        ReportRecord report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException(404, "举报记录不存在"));
        if (report.getStatus() != ReportStatus.PENDING) {
            throw new BusinessException("该举报已被处理过");
        }
        if (req.status() == ReportStatus.PENDING) {
            throw new BusinessException("请选择「已处置」或「已驳回」作为处理状态");
        }

        report.setStatus(req.status());
        report.setHandleAction(req.handleAction() == null ? "NONE" : req.handleAction().trim());
        report.setHandleResult(req.handleResult().trim());
        report.setHandledBy(adminId);
        report.setHandledAt(LocalDateTime.now());
        reportRepository.save(report);

        if (req.status() == ReportStatus.RESOLVED) {
            executeReportAction(adminId, report, req);
        }

        notificationService.send(
                report.getReporter().getId(),
                NotificationType.REPORT,
                "您的举报已处理完成",
                "您提交的举报（#" + report.getId() + "）处理结果【" + req.status().getLabel() + "】：" + report.getHandleResult(),
                "REPORT",
                report.getId()
        );
        return reportService.toResponse(report);
    }

    private void executeReportAction(Long adminId, ReportRecord report, HandleReportRequest req) {
        String action = req.handleAction() == null ? "" : req.handleAction().toUpperCase();
        int penalty = req.creditPenalty() == null ? 0 : Math.abs(req.creditPenalty());

        switch (report.getTargetType()) {
            case ITEM -> {
                itemRepository.findWithDetailsByIdAndDeletedFalse(report.getTargetId()).ifPresent(item -> {
                    if ("FORCE_OFF_SHELF".equals(action) && item.getStatus() != ItemStatus.EXCHANGED && item.getStatus() != ItemStatus.LOCKED) {
                        forceOffShelfItem(item.getId(), new ForceOffShelfRequest("举报核实处置：" + req.handleResult()));
                    }
                    if (penalty > 0) {
                        creditService.adjustCredit(item.getOwner().getId(), -penalty, CreditChangeType.REPORT_PENALTY,
                                "物品违规被举报核实扣分：" + req.handleResult(), report.getId(), true);
                    }
                });
            }
            case USER -> {
                userRepository.findById(report.getTargetId()).ifPresent(user -> {
                    if ("DISABLE_USER".equals(action) && user.getRole() != Role.ADMIN) {
                        updateUserStatus(adminId, user.getId(), new UpdateUserStatusRequest(UserStatus.DISABLED, "举报核实：" + req.handleResult()));
                    }
                    if (penalty > 0) {
                        creditService.adjustCredit(user.getId(), -penalty, CreditChangeType.REPORT_PENALTY,
                                "违规行为被举报核实扣分：" + req.handleResult(), report.getId(), true);
                    }
                });
            }
            case REVIEW -> {
                reviewRepository.findById(report.getTargetId()).ifPresent(review -> {
                    if ("HIDE_REVIEW".equals(action)) {
                        auditReview(review.getId(), new ReviewAuditRequest(ReviewStatus.HIDDEN, "举报核实屏蔽：" + req.handleResult()));
                    }
                    if (penalty > 0) {
                        creditService.adjustCredit(review.getReviewer().getId(), -penalty, CreditChangeType.REPORT_PENALTY,
                                "发表违规评价被举报核实扣分：" + req.handleResult(), report.getId(), true);
                    }
                });
            }
        }
    }
}
