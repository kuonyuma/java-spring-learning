package com.campus.barter.scheduler;

import com.campus.barter.security.JwtService;
import com.campus.barter.service.ExchangeService;
import com.campus.barter.service.ReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TimeoutScheduler {

    private static final Logger log = LoggerFactory.getLogger(TimeoutScheduler.class);

    private final ExchangeService exchangeService;
    private final ReviewService reviewService;
    private final JwtService jwtService;

    public TimeoutScheduler(
            ExchangeService exchangeService,
            ReviewService reviewService,
            JwtService jwtService
    ) {
        this.exchangeService = exchangeService;
        this.reviewService = reviewService;
        this.jwtService = jwtService;
    }

    @Scheduled(fixedDelay = 300_000L, initialDelay = 60_000L)
    public void runMaintenanceTasks() {
        int cancelled = exchangeService.processExpiredOrders();
        int settledReviews = reviewService.processExpiredReviews();
        jwtService.purgeExpiredRevokedTokens();
        if (cancelled > 0 || settledReviews > 0) {
            log.info("TimeoutScheduler finished: cancelledOrders={}, autoSettledReviews={}", cancelled, settledReviews);
        }
    }
}
