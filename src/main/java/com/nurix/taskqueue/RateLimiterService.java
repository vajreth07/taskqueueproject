package com.nurix.taskqueue;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.nurix.taskqueue.config.AppConfig;

@Service
public class RateLimiterService {
    private final ConcurrentHashMap<String, AtomicInteger> requestCounts = new ConcurrentHashMap<>();
    private final AppConfig appConfig;

    public RateLimiterService(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    public boolean tryAcquire(String userId) {
        AtomicInteger count = requestCounts.computeIfAbsent(userId, k -> new AtomicInteger(0));
        return count.incrementAndGet() <= appConfig.getRatelimit().getMaxRequests();
    }

    @Scheduled(fixedRate = 60000)
    public void resetCounts() {
        requestCounts.clear();
    }
}
