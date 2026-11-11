package com.xiqu.xiquplatform.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 登录失败账号锁定服务
 * <p>
 * 安全策略：
 * - 同一账号连续失败 ≥ MAX_ATTEMPTS 次后锁定 LOCK_MINUTES 分钟；
 * - 锁定期间拒绝所有登录尝试，返回「账号已锁定 X 分钟」提示；
 * - 成功登录后自动清空失败计数；
 * - 用 Caffeine 实现，重启后锁会丢失——短期锁定场景可接受（Redis 版同理）。
 */
@Service
public class LoginLockService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    /**
     * 每个账号的失败记录，结构：{failCount, lockedUntilEpochMillis}
     * 锁定状态过期后自动淘汰，正常运行期间失败计数 ≥ 5 时设置 lockedUntil
     */
    private final Cache<String, FailRecord> lockCache = Caffeine.newBuilder()
            .expireAfterAccess(LOCK_MINUTES, TimeUnit.MINUTES)
            .maximumSize(10_000)
            .build();

    /**
     * 账号是否处于锁定状态
     */
    public boolean isLocked(String username) {
        FailRecord record = lockCache.getIfPresent(username);
        if (record == null || record.lockedUntil == 0) {
            return false;
        }
        return System.currentTimeMillis() < record.lockedUntil;
    }

    /**
     * 返回锁定剩余秒数（未锁定返回 0）
     */
    public long lockRemainingSeconds(String username) {
        FailRecord record = lockCache.getIfPresent(username);
        if (record == null || record.lockedUntil == 0) {
            return 0;
        }
        long remain = record.lockedUntil - System.currentTimeMillis();
        return remain > 0 ? remain / 1000 : 0;
    }

    /**
     * 登录失败回调：失败计数 +1，达到阈值后进入锁定
     */
    public void recordFailure(String username) {
        FailRecord record = lockCache.get(username, key -> new FailRecord());
        record.failCount++;
        if (record.failCount >= MAX_ATTEMPTS && record.lockedUntil == 0) {
            record.lockedUntil = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(LOCK_MINUTES);
        }
    }

    /**
     * 登录成功回调：清空失败计数与锁定
     */
    public void recordSuccess(String username) {
        lockCache.invalidate(username);
    }

    private static final class FailRecord {
        int failCount = 0;
        long lockedUntil = 0;
    }
}
