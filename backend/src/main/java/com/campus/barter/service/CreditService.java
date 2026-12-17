package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.CreditLevelUtils;
import com.campus.barter.common.CreditLevelUtils.CreditLevelInfo;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ReviewCreditDtos.CreditLogResponse;
import com.campus.barter.dto.ReviewCreditDtos.CreditOverviewResponse;
import com.campus.barter.entity.CreditLog;
import com.campus.barter.entity.Enums.CreditChangeType;
import com.campus.barter.entity.Enums.NotificationType;
import com.campus.barter.entity.User;
import com.campus.barter.repository.CreditLogRepository;
import com.campus.barter.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditService {

    private final UserRepository userRepository;
    private final CreditLogRepository creditLogRepository;
    private final NotificationService notificationService;

    public CreditService(
            UserRepository userRepository,
            CreditLogRepository creditLogRepository,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.creditLogRepository = creditLogRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public CreditLog recordInitialCredit(User user, int initialScore) {
        user.setCreditScore(initialScore);
        userRepository.save(user);

        CreditLog log = new CreditLog();
        log.setUserId(user.getId());
        log.setDelta(initialScore);
        log.setBalanceAfter(initialScore);
        log.setChangeType(CreditChangeType.INIT);
        log.setReason("注册账号获得初始信用分");
        return creditLogRepository.save(log);
    }

    @Transactional
    public CreditLog adjustCredit(Long userId, int delta, CreditChangeType type, String reason, Long refId, boolean notifyUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        int current = user.getCreditScore() == null ? 100 : user.getCreditScore();
        int updated = Math.max(0, Math.min(200, current + delta));
        int actualDelta = updated - current;

        user.setCreditScore(updated);
        userRepository.save(user);

        CreditLog log = new CreditLog();
        log.setUserId(userId);
        log.setDelta(actualDelta);
        log.setBalanceAfter(updated);
        log.setChangeType(type);
        log.setReason(reason);
        log.setRefId(refId);
        CreditLog saved = creditLogRepository.save(log);

        if (notifyUser) {
            String sign = actualDelta >= 0 ? "+" : "";
            notificationService.send(
                    userId,
                    NotificationType.CREDIT,
                    "信用分变动通知（" + sign + actualDelta + "）",
                    reason + "，当前信用分：" + updated + "（" + CreditLevelUtils.resolve(updated).name() + "）",
                    "CREDIT",
                    saved.getId()
            );
        }
        return saved;
    }

    public CreditOverviewResponse getOverview(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        int score = user.getCreditScore();
        CreditLevelInfo current = CreditLevelUtils.resolve(score);
        CreditLevelInfo next = null;
        Integer scoreToNext = null;
        for (int i = CreditLevelUtils.ALL_LEVELS.size() - 1; i >= 0; i--) {
            CreditLevelInfo candidate = CreditLevelUtils.ALL_LEVELS.get(i);
            if (candidate.minScore() > score) {
                next = candidate;
                scoreToNext = candidate.minScore() - score;
                break;
            }
        }
        return new CreditOverviewResponse(score, current, next, scoreToNext, CreditLevelUtils.ALL_LEVELS);
    }

    public PageResult<CreditLogResponse> getCreditLogs(Long userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<CreditLog> logs = creditLogRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return PageResult.from(logs.map(l -> new CreditLogResponse(
                l.getId(),
                l.getUserId(),
                l.getDelta(),
                l.getBalanceAfter(),
                l.getChangeType(),
                l.getChangeType().getLabel(),
                l.getReason(),
                l.getRefId(),
                l.getCreatedAt()
        )));
    }
}
