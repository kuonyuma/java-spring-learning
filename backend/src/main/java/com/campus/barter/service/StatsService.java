package com.campus.barter.service;

import com.campus.barter.common.CreditLevelUtils;
import com.campus.barter.dto.AdminDtos.*;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.entity.ExchangeOrder;
import com.campus.barter.entity.User;
import com.campus.barter.repository.ExchangeOrderRepository;
import com.campus.barter.repository.ItemRepository;
import com.campus.barter.repository.ReportRecordRepository;
import com.campus.barter.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StatsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MM-dd");

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ExchangeOrderRepository orderRepository;
    private final ReportRecordRepository reportRepository;

    public StatsService(
            UserRepository userRepository,
            ItemRepository itemRepository,
            ExchangeOrderRepository orderRepository,
            ReportRecordRepository reportRepository
    ) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.orderRepository = orderRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(int days) {
        int windowDays = Math.min(Math.max(days, 7), 30);

        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long totalItems = itemRepository.countByDeletedFalse();
        long onShelfItems = itemRepository.countByStatusAndDeletedFalse(ItemStatus.ON_SHELF);
        long totalOrders = orderRepository.count();
        long completedOrders = orderRepository.countByStatus(ExchangeStatus.COMPLETED);
        long rejectedOrders = orderRepository.countByStatus(ExchangeStatus.REJECTED);
        long cancelledOrders = orderRepository.countByStatus(ExchangeStatus.CANCELLED);
        long arbitrationCancelledOrders = orderRepository.countByStatus(ExchangeStatus.ARBITRATION_CANCELLED);

        long closedOrders = completedOrders + rejectedOrders + cancelledOrders + arbitrationCancelledOrders;
        double successRate = closedOrders == 0
                ? (totalOrders == 0 ? 0.0 : Math.round((completedOrders * 1000.0) / totalOrders) / 10.0)
                : Math.round((completedOrders * 1000.0) / closedOrders) / 10.0;

        long pendingItemAudits = itemRepository.countByStatusAndDeletedFalse(ItemStatus.PENDING_REVIEW);
        long pendingCertAudits = userRepository.countByCertStatus(CertStatus.PENDING);
        long pendingReports = reportRepository.countByStatus(ReportStatus.PENDING);
        long disputedOrders = orderRepository.countByDisputeFlagTrueAndStatusIn(
                List.of(ExchangeStatus.ACCEPTED, ExchangeStatus.BOTH_CONFIRMED, ExchangeStatus.AWAITING_MEETUP)
        );

        // 1. 订单状态分布
        List<NameValueStat> statusDist = new ArrayList<>();
        for (ExchangeStatus st : ExchangeStatus.values()) {
            long cnt = orderRepository.countByStatus(st);
            if (cnt > 0) {
                statusDist.add(new NameValueStat(st.getLabel(), cnt));
            }
        }

        // 2. 热门品类（物品数 + 已完成交换数）
        Map<String, Long> completedByCat = new HashMap<>();
        for (Object[] row : orderRepository.countCompletedExchangesByCategory(ExchangeStatus.COMPLETED)) {
            completedByCat.put((String) row[0], ((Number) row[1]).longValue());
        }
        List<CategoryStatItem> hotCategories = new ArrayList<>();
        for (Object[] row : itemRepository.countItemsByCategory()) {
            String catName = (String) row[1];
            long itemCnt = ((Number) row[2]).longValue();
            long compCnt = completedByCat.getOrDefault(catName, 0L);
            hotCategories.add(new CategoryStatItem(catName, itemCnt, compCnt));
        }

        // 3. 近 N 天用户增长与交换趋势
        LocalDate startDate = LocalDate.now().minusDays(windowDays - 1L);
        LocalDateTime startDateTime = startDate.atStartOfDay();

        List<User> recentStudents = userRepository.findByRoleAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(Role.STUDENT, startDateTime);
        List<ExchangeOrder> recentOrders = orderRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(startDateTime);

        Map<LocalDate, Long> userDayMap = new HashMap<>();
        for (User u : recentStudents) {
            userDayMap.merge(u.getCreatedAt().toLocalDate(), 1L, Long::sum);
        }
        Map<LocalDate, Long> orderDayMap = new HashMap<>();
        Map<LocalDate, Long> completedDayMap = new HashMap<>();
        for (ExchangeOrder o : recentOrders) {
            orderDayMap.merge(o.getCreatedAt().toLocalDate(), 1L, Long::sum);
            if (o.getStatus() == ExchangeStatus.COMPLETED && o.getCompletedAt() != null) {
                completedDayMap.merge(o.getCompletedAt().toLocalDate(), 1L, Long::sum);
            }
        }

        List<DailyTrendPoint> trends = new ArrayList<>();
        for (int i = 0; i < windowDays; i++) {
            LocalDate d = startDate.plusDays(i);
            trends.add(new DailyTrendPoint(
                    d.format(DATE_FMT),
                    userDayMap.getOrDefault(d, 0L),
                    orderDayMap.getOrDefault(d, 0L),
                    completedDayMap.getOrDefault(d, 0L)
            ));
        }

        // 4. 信用等级分布
        Map<String, Long> creditBuckets = new LinkedHashMap<>();
        CreditLevelUtils.ALL_LEVELS.forEach(lvl -> creditBuckets.put(lvl.name(), 0L));
        for (User student : userRepository.findByRole(Role.STUDENT)) {
            String levelName = CreditLevelUtils.resolve(student.getCreditScore()).name();
            creditBuckets.merge(levelName, 1L, Long::sum);
        }
        List<NameValueStat> creditDist = creditBuckets.entrySet().stream()
                .map(e -> new NameValueStat(e.getKey(), e.getValue()))
                .toList();

        return new DashboardStatsResponse(
                totalStudents,
                totalItems,
                onShelfItems,
                totalOrders,
                completedOrders,
                successRate,
                pendingItemAudits,
                pendingCertAudits,
                pendingReports,
                disputedOrders,
                statusDist,
                hotCategories,
                trends,
                creditDist
        );
    }
}
