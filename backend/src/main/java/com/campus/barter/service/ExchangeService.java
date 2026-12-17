package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.CreditLevelUtils;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ExchangeDtos.*;
import com.campus.barter.dto.ReviewCreditDtos.ReviewResponse;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.entity.*;
import com.campus.barter.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

@Service
public class ExchangeService {

    private static final List<ExchangeStatus> ACTIVE_STATUSES = List.of(
            ExchangeStatus.PENDING,
            ExchangeStatus.ACCEPTED,
            ExchangeStatus.BOTH_CONFIRMED,
            ExchangeStatus.AWAITING_MEETUP
    );
    private static final List<ExchangeStatus> LOCKED_STATUSES = List.of(
            ExchangeStatus.ACCEPTED,
            ExchangeStatus.BOTH_CONFIRMED,
            ExchangeStatus.AWAITING_MEETUP
    );
    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ExchangeOrderRepository orderRepository;
    private final ExchangeMessageRepository messageRepository;
    private final ExchangeReviewRepository reviewRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final ItemService itemService;
    private final NotificationService notificationService;
    private final SystemConfigService configService;

    public ExchangeService(
            ExchangeOrderRepository orderRepository,
            ExchangeMessageRepository messageRepository,
            ExchangeReviewRepository reviewRepository,
            ItemRepository itemRepository,
            UserRepository userRepository,
            UserService userService,
            ItemService itemService,
            NotificationService notificationService,
            SystemConfigService configService
    ) {
        this.orderRepository = orderRepository;
        this.messageRepository = messageRepository;
        this.reviewRepository = reviewRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.itemService = itemService;
        this.notificationService = notificationService;
        this.configService = configService;
    }

    @Transactional
    public ExchangeDetailResponse createOrder(Long initiatorId, CreateExchangeRequest req) {
        User initiator = userService.getByIdOrThrow(initiatorId);
        Item targetItem = itemRepository.findWithDetailsByIdAndDeletedFalse(req.targetItemId())
                .orElseThrow(() -> new BusinessException(404, "目标物品不存在或已下架"));
        Item offerItem = itemRepository.findWithDetailsByIdAndDeletedFalse(req.offerItemId())
                .orElseThrow(() -> new BusinessException(404, "您选择的交换物品不存在"));

        if (targetItem.getOwner().getId().equals(initiatorId)) {
            throw new BusinessException("不能向自己发布的物品发起交换");
        }
        if (!offerItem.getOwner().getId().equals(initiatorId)) {
            throw new BusinessException(403, "只能选择自己发布的物品作为交换物");
        }
        if (targetItem.getStatus() != ItemStatus.ON_SHELF) {
            throw new BusinessException("目标物品当前不可交换（状态：" + targetItem.getStatus().getLabel() + "）");
        }
        if (offerItem.getStatus() != ItemStatus.ON_SHELF) {
            throw new BusinessException("您选择的交换物品当前不在架，请更换其他物品");
        }
        if (orderRepository.existsDuplicateActivePair(offerItem.getId(), targetItem.getId(), ACTIVE_STATUSES)) {
            throw new BusinessException("该对物品已存在进行中的交换意向，请勿重复发起");
        }

        int maxActive = CreditLevelUtils.maxActiveInitiatedOrders(initiator.getCreditScore());
        long currentActive = orderRepository.countActiveInitiatedByUser(initiatorId, ACTIVE_STATUSES);
        if (currentActive >= maxActive) {
            throw new BusinessException("您当前信用等级最多同时发起 " + maxActive + " 个进行中的交换意向");
        }

        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo(generateOrderNo());
        order.setInitiator(initiator);
        order.setRecipient(targetItem.getOwner());
        order.setOfferItem(offerItem);
        order.setTargetItem(targetItem);
        order.setStatus(ExchangeStatus.PENDING);
        String initMsg = (req.message() == null || req.message().isBlank())
                ? "你好，我想用我的《" + offerItem.getTitle() + "》换你的《" + targetItem.getTitle() + "》，方便聊聊吗？"
                : req.message().trim();
        order.setInitialMessage(initMsg);
        order = orderRepository.save(order);

        saveMessage(order.getId(), initiator, initMsg, MessageType.TEXT);

        notificationService.send(
                targetItem.getOwner().getId(),
                NotificationType.EXCHANGE,
                "收到新的交换意向",
                initiator.getNickname() + " 想用《" + offerItem.getTitle() + "》交换您的《" + targetItem.getTitle() + "》",
                "EXCHANGE",
                order.getId()
        );

        return getOrderDetail(order.getId(), initiatorId, false);
    }

    @Transactional(readOnly = true)
    public PageResult<ExchangeOrderResponse> listMyOrders(Long userId, String roleFilter, ExchangeStatus status, int page, int size) {
        String normalizedRole = roleFilter == null ? "ALL" : roleFilter.toUpperCase();
        if (!Set.of("ALL", "INITIATOR", "RECIPIENT").contains(normalizedRole)) {
            normalizedRole = "ALL";
        }
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ExchangeOrder> orders = orderRepository.findMyOrders(userId, normalizedRole, status, pageable);
        return PageResult.from(orders.map(o -> toOrderResponse(o, userId, false)));
    }

    @Transactional(readOnly = true)
    public ExchangeDetailResponse getOrderDetail(Long orderId, Long viewerId, boolean isAdmin) {
        ExchangeOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new BusinessException(404, "交换订单不存在"));
        boolean isInitiator = order.getInitiator().getId().equals(viewerId);
        boolean isRecipient = order.getRecipient().getId().equals(viewerId);
        if (!isAdmin && !isInitiator && !isRecipient) {
            throw new BusinessException(403, "无权查看他人的交换订单");
        }

        List<ExchangeMessageResponse> messages = messageRepository.findByOrderIdOrderByCreatedAtAscIdAsc(orderId)
                .stream()
                .map(this::toMessageResponse)
                .toList();

        List<ReviewResponse> reviews = reviewRepository.findByOrderIdOrderByCreatedAtAsc(orderId)
                .stream()
                .filter(r -> isAdmin || r.getStatus() == ReviewStatus.VISIBLE || r.getReviewer().getId().equals(viewerId))
                .map(ReviewService::toReviewResponse)
                .toList();

        String myRole = isAdmin ? "ADMIN" : (isInitiator ? "INITIATOR" : "RECIPIENT");
        boolean revealContacts = isAdmin || order.getStatus() == ExchangeStatus.ACCEPTED
                || order.getStatus() == ExchangeStatus.BOTH_CONFIRMED
                || order.getStatus() == ExchangeStatus.AWAITING_MEETUP
                || order.getStatus() == ExchangeStatus.COMPLETED;

        return new ExchangeDetailResponse(
                toOrderResponse(order, viewerId, isAdmin),
                messages,
                reviews,
                myRole,
                revealContacts ? order.getInitiator().getContactInfo() : null,
                revealContacts ? order.getRecipient().getContactInfo() : null
        );
    }

    @Transactional
    public ExchangeMessageResponse sendMessage(Long userId, Long orderId, SendMessageRequest req) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (!order.getStatus().isActive()) {
            throw new BusinessException("订单已结束，无法继续发送协商留言");
        }
        User sender = userService.getByIdOrThrow(userId);
        ExchangeMessage saved = saveMessage(orderId, sender, req.content().trim(), MessageType.TEXT);

        Long counterpartyId = order.getInitiator().getId().equals(userId)
                ? order.getRecipient().getId()
                : order.getInitiator().getId();
        notificationService.send(
                counterpartyId,
                NotificationType.MESSAGE,
                "收到新的交换协商留言",
                sender.getNickname() + " 在订单 " + order.getOrderNo() + " 中留言：" + truncate(req.content().trim(), 60),
                "EXCHANGE",
                orderId
        );
        return toMessageResponse(saved);
    }

    @Transactional
    public ExchangeDetailResponse acceptOrder(Long userId, Long orderId, DecisionRequest req) {
        ExchangeOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new BusinessException(404, "交换订单不存在"));
        if (!order.getRecipient().getId().equals(userId)) {
            throw new BusinessException(403, "仅物品发布方（接收方）可接受该交换意向");
        }
        if (order.getStatus() != ExchangeStatus.PENDING) {
            throw new BusinessException("当前订单状态为「" + order.getStatus().getLabel() + "」，无法执行接受操作");
        }

        Item offerItem = order.getOfferItem();
        Item targetItem = order.getTargetItem();
        if (offerItem.getStatus() != ItemStatus.ON_SHELF || targetItem.getStatus() != ItemStatus.ON_SHELF) {
            throw new BusinessException("交易双方中存在已下架或被其他订单锁定的物品，无法接受");
        }

        // 原子锁定双方物品，防止一物多换
        offerItem.setStatus(ItemStatus.LOCKED);
        targetItem.setStatus(ItemStatus.LOCKED);
        itemRepository.save(offerItem);
        itemRepository.save(targetItem);

        order.setStatus(ExchangeStatus.ACCEPTED);
        orderRepository.save(order);

        // 自动关闭涉及这两件物品的其他待处理意向单
        List<ExchangeOrder> competing = orderRepository.findCompetingOrders(
                ExchangeStatus.PENDING, orderId, List.of(offerItem.getId(), targetItem.getId())
        );
        for (ExchangeOrder other : competing) {
            other.setStatus(ExchangeStatus.CANCELLED);
            other.setCancelReason("目标物品或交换物已与其他订单达成交换意向，系统自动关闭");
            orderRepository.save(other);
            notificationService.send(
                    other.getInitiator().getId(),
                    NotificationType.EXCHANGE,
                    "交换意向已自动关闭",
                    "订单 " + other.getOrderNo() + " 因相关物品已进入其他交换流程而自动关闭",
                    "EXCHANGE",
                    other.getId()
            );
        }

        String sysNote = "接收方已接受交换意向，双方物品已锁定。" + (req != null && req.reason() != null && !req.reason().isBlank() ? "备注：" + req.reason().trim() : "请双方点击「确认交换条款」。");
        saveMessage(orderId, order.getRecipient(), sysNote, MessageType.SYSTEM);

        notificationService.send(
                order.getInitiator().getId(),
                NotificationType.EXCHANGE,
                "交换意向已被接受",
                order.getRecipient().getNickname() + " 已接受您的交换请求，请尽快确认交换条款并约定线下履约！",
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse rejectOrder(Long userId, Long orderId, DecisionRequest req) {
        ExchangeOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new BusinessException(404, "交换订单不存在"));
        if (!order.getRecipient().getId().equals(userId)) {
            throw new BusinessException(403, "仅物品发布方（接收方）可拒绝该交换意向");
        }
        if (order.getStatus() != ExchangeStatus.PENDING) {
            throw new BusinessException("当前订单状态不支持拒绝操作");
        }
        order.setStatus(ExchangeStatus.REJECTED);
        order.setCancelReason(req != null && req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "对方拒绝了交换意向");
        orderRepository.save(order);

        saveMessage(orderId, order.getRecipient(), "接收方拒绝了本次交换意向。原因：" + order.getCancelReason(), MessageType.SYSTEM);
        notificationService.send(
                order.getInitiator().getId(),
                NotificationType.EXCHANGE,
                "交换意向被拒绝",
                order.getRecipient().getNickname() + " 拒绝了订单 " + order.getOrderNo() + "：" + order.getCancelReason(),
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse cancelOrder(Long userId, Long orderId, DecisionRequest req) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (!order.getStatus().isActive()) {
            throw new BusinessException("订单已结束，无法撤销");
        }
        if (order.getStatus() == ExchangeStatus.PENDING && !order.getInitiator().getId().equals(userId)) {
            throw new BusinessException(403, "意向中状态仅允许发起方撤销，接收方请使用「拒绝」操作");
        }
        if (Boolean.TRUE.equals(order.getCodeVerified())) {
            throw new BusinessException("线下核销码已验证通过，不可直接取消；如有争议请申请纠纷仲裁");
        }

        boolean wasLocked = order.getStatus().isLockedPhase();
        order.setStatus(ExchangeStatus.CANCELLED);
        String reason = (req != null && req.reason() != null && !req.reason().isBlank())
                ? req.reason().trim()
                : "主动取消交换";
        order.setCancelReason(reason);
        orderRepository.save(order);

        if (wasLocked) {
            releaseItemsIfLocked(order);
        }

        User actor = userService.getByIdOrThrow(userId);
        saveMessage(orderId, actor, actor.getNickname() + " 取消了本次交换，原因：" + reason, MessageType.SYSTEM);

        Long counterpartyId = order.getInitiator().getId().equals(userId)
                ? order.getRecipient().getId()
                : order.getInitiator().getId();
        notificationService.send(
                counterpartyId,
                NotificationType.EXCHANGE,
                "交换订单已取消",
                actor.getNickname() + " 取消了订单 " + order.getOrderNo() + "（" + reason + "）" + (wasLocked ? "，物品已恢复在架" : ""),
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse confirmTerms(Long userId, Long orderId) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (order.getStatus() != ExchangeStatus.ACCEPTED) {
            throw new BusinessException("仅「已接受」状态的订单需要双方确认交换条款");
        }

        boolean isInitiator = order.getInitiator().getId().equals(userId);
        if (isInitiator) {
            if (Boolean.TRUE.equals(order.getInitiatorConfirmed())) {
                throw new BusinessException("您已确认过交换条款，请等待对方确认");
            }
            order.setInitiatorConfirmed(true);
        } else {
            if (Boolean.TRUE.equals(order.getRecipientConfirmed())) {
                throw new BusinessException("您已确认过交换条款，请等待对方确认");
            }
            order.setRecipientConfirmed(true);
        }

        User actor = userService.getByIdOrThrow(userId);
        if (Boolean.TRUE.equals(order.getInitiatorConfirmed()) && Boolean.TRUE.equals(order.getRecipientConfirmed())) {
            order.setStatus(ExchangeStatus.BOTH_CONFIRMED);
            saveMessage(orderId, actor, "双方均已确认交换条款！状态已进入「双方确认」，请约定线下见面时间与地点。", MessageType.SYSTEM);
            notificationService.send(order.getInitiator().getId(), NotificationType.EXCHANGE, "双方已确认交换条款",
                    "订单 " + order.getOrderNo() + " 已进入「双方确认」阶段，请尽快约定线下见面时间地点", "EXCHANGE", orderId);
            notificationService.send(order.getRecipient().getId(), NotificationType.EXCHANGE, "双方已确认交换条款",
                    "订单 " + order.getOrderNo() + " 已进入「双方确认」阶段，请尽快约定线下见面时间地点", "EXCHANGE", orderId);
        } else {
            saveMessage(orderId, actor, actor.getNickname() + " 已确认交换条款，等待另一方确认。", MessageType.SYSTEM);
            Long counterpartyId = isInitiator ? order.getRecipient().getId() : order.getInitiator().getId();
            notificationService.send(counterpartyId, NotificationType.EXCHANGE, "对方已确认交换条款",
                    actor.getNickname() + " 已确认订单 " + order.getOrderNo() + " 的交换条款，请您尽快确认", "EXCHANGE", orderId);
        }

        orderRepository.save(order);
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse scheduleMeetup(Long userId, Long orderId, ScheduleMeetupRequest req) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (order.getStatus() != ExchangeStatus.BOTH_CONFIRMED && order.getStatus() != ExchangeStatus.AWAITING_MEETUP) {
            throw new BusinessException("请先完成「双方确认」后再约定线下履约时间地点");
        }
        if (Boolean.TRUE.equals(order.getCodeVerified())) {
            throw new BusinessException("核销码已验证，无法修改履约约定");
        }

        order.setMeetupTime(req.meetupTime());
        order.setMeetupLocation(req.meetupLocation().trim());
        order.setMeetupNote(req.meetupNote() == null ? null : req.meetupNote().trim());
        if (order.getVerifyCode() == null || order.getVerifyCode().isBlank()) {
            order.setVerifyCode(generateVerifyCode());
        }
        order.setStatus(ExchangeStatus.AWAITING_MEETUP);
        orderRepository.save(order);

        User actor = userService.getByIdOrThrow(userId);
        saveMessage(orderId, actor,
                "已约定线下履约：时间 " + req.meetupTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        + "，地点 " + order.getMeetupLocation() + "。系统已生成 6 位核销码供线下见面核验。",
                MessageType.SYSTEM);

        Long counterpartyId = order.getInitiator().getId().equals(userId)
                ? order.getRecipient().getId()
                : order.getInitiator().getId();
        notificationService.send(
                counterpartyId,
                NotificationType.EXCHANGE,
                "已约定线下交换时间地点",
                "订单 " + order.getOrderNo() + " 已进入「待履约」，地点：" + order.getMeetupLocation() + "，请按时线下见面核销",
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse verifyMeetupCode(Long userId, Long orderId, VerifyCodeRequest req) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (order.getStatus() != ExchangeStatus.AWAITING_MEETUP) {
            throw new BusinessException("仅「待履约」状态的订单可输入核销码");
        }
        if (!order.getInitiator().getId().equals(userId)) {
            throw new BusinessException(403, "核销码由接收方在线下出示，请由发起方输入核销码进行验证");
        }
        if (Boolean.TRUE.equals(order.getCodeVerified())) {
            throw new BusinessException("核销码已验证通过，请等待对方最终确认完成");
        }
        if (order.getVerifyCode() == null || !order.getVerifyCode().equals(req.verifyCode().trim())) {
            throw new BusinessException("核销码错误，请与对方核对后重新输入");
        }

        order.setCodeVerified(true);
        order.setCodeVerifiedAt(LocalDateTime.now());
        orderRepository.save(order);

        saveMessage(orderId, order.getInitiator(), "发起方已完成线下核销码验证，等待接收方最终确认完成交换。", MessageType.SYSTEM);
        notificationService.send(
                order.getRecipient().getId(),
                NotificationType.EXCHANGE,
                "对方已验证核销码，请确认完成",
                "订单 " + order.getOrderNo() + " 核销码校验通过，确认收到交换物品后请点击「确认交换完成」",
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse confirmComplete(Long userId, Long orderId) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (order.getStatus() != ExchangeStatus.AWAITING_MEETUP) {
            throw new BusinessException("当前订单状态无法确认完成");
        }
        if (!order.getRecipient().getId().equals(userId)) {
            throw new BusinessException(403, "请等待接收方在核销码校验通过后确认交换完成");
        }
        if (!Boolean.TRUE.equals(order.getCodeVerified())) {
            throw new BusinessException("发起方尚未输入并验证线下核销码，请先完成核销码校验");
        }

        order.setStatus(ExchangeStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);

        // 原子将双方物品置为「已交换」并更新完成次数
        Item offerItem = order.getOfferItem();
        Item targetItem = order.getTargetItem();
        offerItem.setStatus(ItemStatus.EXCHANGED);
        targetItem.setStatus(ItemStatus.EXCHANGED);
        itemRepository.save(offerItem);
        itemRepository.save(targetItem);

        User initiator = order.getInitiator();
        User recipient = order.getRecipient();
        initiator.setCompletedExchanges(initiator.getCompletedExchanges() + 1);
        recipient.setCompletedExchanges(recipient.getCompletedExchanges() + 1);
        userRepository.save(initiator);
        userRepository.save(recipient);

        saveMessage(orderId, recipient, "接收方已确认收货，交换圆满完成！双方物品状态已更新为「已交换」，请互相评价以结算信用分。", MessageType.SYSTEM);

        notificationService.send(initiator.getId(), NotificationType.REVIEW, "交换已完成，邀请您进行互评",
                "订单 " + order.getOrderNo() + " 已完成，快去给对方打分评价吧（双方互评后自动更新信用分）", "EXCHANGE", orderId);
        notificationService.send(recipient.getId(), NotificationType.REVIEW, "交换已完成，邀请您进行互评",
                "订单 " + order.getOrderNo() + " 已完成，快去给对方打分评价吧（双方互评后自动更新信用分）", "EXCHANGE", orderId);

        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public ExchangeDetailResponse raiseDispute(Long userId, Long orderId, DisputeRequest req) {
        ExchangeOrder order = requireParticipantOrder(orderId, userId);
        if (!order.getStatus().isLockedPhase()) {
            throw new BusinessException("仅进行中的锁定交换订单（已接受/双方确认/待履约）可申请纠纷仲裁");
        }
        order.setDisputeFlag(true);
        order.setDisputeReason(req.reason().trim());
        order.setDisputeByUserId(userId);
        orderRepository.save(order);

        User actor = userService.getByIdOrThrow(userId);
        saveMessage(orderId, actor, actor.getNickname() + " 已发起平台纠纷仲裁申请，理由：" + order.getDisputeReason(), MessageType.SYSTEM);

        Long counterpartyId = order.getInitiator().getId().equals(userId)
                ? order.getRecipient().getId()
                : order.getInitiator().getId();
        notificationService.send(
                counterpartyId,
                NotificationType.EXCHANGE,
                "订单收到纠纷仲裁申请",
                actor.getNickname() + " 对订单 " + order.getOrderNo() + " 申请了管理员纠纷仲裁，请保留沟通记录等待处理",
                "EXCHANGE",
                orderId
        );
        return getOrderDetail(orderId, userId, false);
    }

    @Transactional
    public int processExpiredOrders() {
        int count = 0;
        int pendingHours = configService.getInt(SystemConfigService.KEY_PENDING_TIMEOUT_HOURS, 72);
        int meetupHours = configService.getInt(SystemConfigService.KEY_MEETUP_TIMEOUT_HOURS, 168);

        LocalDateTime pendingCutoff = LocalDateTime.now().minusHours(pendingHours);
        List<ExchangeOrder> expiredPending = orderRepository.findByStatusAndCreatedAtBefore(ExchangeStatus.PENDING, pendingCutoff);
        for (ExchangeOrder order : expiredPending) {
            order.setStatus(ExchangeStatus.CANCELLED);
            order.setCancelReason("超过 " + pendingHours + " 小时未处理，系统超时自动关闭");
            orderRepository.save(order);
            notificationService.send(order.getInitiator().getId(), NotificationType.EXCHANGE, "交换意向超时自动关闭",
                    "订单 " + order.getOrderNo() + " 因对方超时未处理已自动关闭", "EXCHANGE", order.getId());
            notificationService.send(order.getRecipient().getId(), NotificationType.EXCHANGE, "交换意向超时自动关闭",
                    "订单 " + order.getOrderNo() + " 因超时未响应已自动关闭", "EXCHANGE", order.getId());
            count++;
        }

        LocalDateTime meetupCutoff = LocalDateTime.now().minusHours(meetupHours);
        List<ExchangeOrder> expiredMeetup = orderRepository.findByStatusInAndUpdatedAtBefore(LOCKED_STATUSES, meetupCutoff);
        for (ExchangeOrder order : expiredMeetup) {
            if (Boolean.TRUE.equals(order.getDisputeFlag())) {
                continue; // 纠纷中订单等待管理员仲裁，不自动取消
            }
            order.setStatus(ExchangeStatus.CANCELLED);
            order.setCancelReason("超过 " + meetupHours + " 小时未完成线下履约核销，系统超时自动取消并释放物品");
            orderRepository.save(order);
            releaseItemsIfLocked(order);
            notificationService.send(order.getInitiator().getId(), NotificationType.EXCHANGE, "订单履约超时自动取消",
                    "订单 " + order.getOrderNo() + " 因超时未完成线下核销已自动取消，物品已恢复在架", "EXCHANGE", order.getId());
            notificationService.send(order.getRecipient().getId(), NotificationType.EXCHANGE, "订单履约超时自动取消",
                    "订单 " + order.getOrderNo() + " 因超时未完成线下核销已自动取消，物品已恢复在架", "EXCHANGE", order.getId());
            count++;
        }
        return count;
    }

    public void releaseItemsIfLocked(ExchangeOrder order) {
        Item offerItem = order.getOfferItem();
        Item targetItem = order.getTargetItem();
        if (offerItem.getStatus() == ItemStatus.LOCKED) {
            offerItem.setStatus(ItemStatus.ON_SHELF);
            itemRepository.save(offerItem);
        }
        if (targetItem.getStatus() == ItemStatus.LOCKED) {
            targetItem.setStatus(ItemStatus.ON_SHELF);
            itemRepository.save(targetItem);
        }
    }

    private ExchangeOrder requireParticipantOrder(Long orderId, Long userId) {
        ExchangeOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new BusinessException(404, "交换订单不存在"));
        if (!order.getInitiator().getId().equals(userId) && !order.getRecipient().getId().equals(userId)) {
            throw new BusinessException(403, "仅交换双方可操作该订单");
        }
        return order;
    }

    private ExchangeMessage saveMessage(Long orderId, User sender, String content, MessageType type) {
        ExchangeMessage msg = new ExchangeMessage();
        msg.setOrderId(orderId);
        msg.setSender(sender);
        msg.setContent(content);
        msg.setMsgType(type);
        return messageRepository.save(msg);
    }

    private String generateOrderNo() {
        return "EX" + LocalDateTime.now().format(ORDER_NO_FMT) + String.format("%04d", RANDOM.nextInt(10000));
    }

    private String generateVerifyCode() {
        return String.format("%06d", RANDOM.nextInt(1000000));
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    public ExchangeMessageResponse toMessageResponse(ExchangeMessage m) {
        return new ExchangeMessageResponse(
                m.getId(),
                m.getOrderId(),
                m.getSender().getId(),
                m.getSender().getNickname(),
                m.getSender().getAvatar(),
                m.getContent(),
                m.getMsgType(),
                m.getCreatedAt()
        );
    }

    public ExchangeOrderResponse toOrderResponse(ExchangeOrder o, Long viewerId, boolean isAdmin) {
        boolean isRecipient = viewerId != null && o.getRecipient().getId().equals(viewerId);
        boolean isInitiator = viewerId != null && o.getInitiator().getId().equals(viewerId);
        // 核销码仅展示给接收方与管理员（线下由接收方出示，发起方输入校验）
        String visibleCode = (isAdmin || isRecipient || Boolean.TRUE.equals(o.getCodeVerified())) ? o.getVerifyCode() : null;

        boolean myReviewed = false;
        boolean otherReviewed = false;
        if (o.getStatus() == ExchangeStatus.COMPLETED && (isInitiator || isRecipient)) {
            Long otherId = isInitiator ? o.getRecipient().getId() : o.getInitiator().getId();
            myReviewed = reviewRepository.existsByOrderIdAndReviewerId(o.getId(), viewerId);
            otherReviewed = reviewRepository.existsByOrderIdAndReviewerId(o.getId(), otherId);
        }

        return new ExchangeOrderResponse(
                o.getId(),
                o.getOrderNo(),
                o.getStatus(),
                o.getStatus().getLabel(),
                userService.toPublic(o.getInitiator()),
                userService.toPublic(o.getRecipient()),
                toItemBrief(o.getOfferItem()),
                toItemBrief(o.getTargetItem()),
                o.getInitialMessage(),
                o.getInitiatorConfirmed(),
                o.getRecipientConfirmed(),
                o.getMeetupTime(),
                o.getMeetupLocation(),
                o.getMeetupNote(),
                visibleCode,
                o.getCodeVerified(),
                o.getCodeVerifiedAt(),
                o.getCancelReason(),
                o.getDisputeFlag(),
                o.getDisputeReason(),
                o.getArbitrationResult(),
                o.getLiableParty(),
                o.getCreditSettled(),
                myReviewed,
                otherReviewed,
                o.getCompletedAt(),
                o.getCreatedAt(),
                o.getUpdatedAt()
        );
    }

    private OrderItemBrief toItemBrief(Item item) {
        List<String> images = itemService.parseImages(item.getImagesJson());
        return new OrderItemBrief(
                item.getId(),
                item.getTitle(),
                images.isEmpty() ? "" : images.get(0),
                item.getCategory().getName(),
                item.getConditionLevel().getLabel(),
                item.getStatus().getLabel()
        );
    }
}
