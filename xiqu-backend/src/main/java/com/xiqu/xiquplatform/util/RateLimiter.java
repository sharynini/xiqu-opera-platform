package com.xiqu.xiquplatform.util;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 基于 Caffeine 的本地固定窗口限流器
 * 单机部署场景使用；多实例部署时应替换为 Redis 实现
 */
@Component
public class RateLimiter {

    /**
     * 窗口计数缓存，key = 业务键 + 窗口序号
     * 最长窗口为 1 天（AI 每日配额），缓存保留 25 小时，过期窗口由 Caffeine 自动清理
     * 注意：保留时长必须大于最长窗口，否则长窗口计数会被提前清掉、配额失效
     */
    private final Cache<String, AtomicInteger> counters = Caffeine.newBuilder()
            .expireAfterWrite(25, TimeUnit.HOURS)
            .maximumSize(200_000)
            .build();

    /**
     * 尝试获取一次访问许可
     *
     * @param key         限流维度键（如 "ai-chat:1.2.3.4"）
     * @param maxRequests 窗口内最大请求数
     * @param window      窗口长度
     * @return true-放行，false-触发限流
     */
    public boolean tryAcquire(String key, int maxRequests, Duration window) {
        long windowSeq = System.currentTimeMillis() / window.toMillis();
        String windowKey = key + ":" + windowSeq;
        AtomicInteger counter = counters.get(windowKey, k -> new AtomicInteger(0));
        return counter.incrementAndGet() <= maxRequests;
    }
}
