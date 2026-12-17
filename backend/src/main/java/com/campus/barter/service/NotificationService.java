package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ReportNotificationDtos.NotificationResponse;
import com.campus.barter.entity.Enums.NotificationType;
import com.campus.barter.entity.Notification;
import com.campus.barter.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void send(Long userId, NotificationType type, String title, String content, String refType, Long refId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRefType(refType);
        notification.setRefId(refId);
        notification.setIsRead(false);
        notificationRepository.save(notification);
    }

    public PageResult<NotificationResponse> listMyNotifications(Long userId, Boolean unreadOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<Notification> result = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findByUserIdAndIsReadOrderByCreatedAtDescIdDesc(userId, false, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return PageResult.from(result.map(this::toResponse));
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(404, "通知不存在"));
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作他人消息通知");
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllAsRead(userId);
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getContent(),
                n.getRefType(),
                n.getRefId(),
                n.getIsRead(),
                n.getCreatedAt()
        );
    }
}
