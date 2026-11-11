package com.xiqu.xiquplatform.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 本地缓存配置（Caffeine）
 * 用于缓存热点只读数据，降低数据库压力。
 * 注意：带副作用的接口（如浏览量自增的详情接口）不参与缓存。
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CACHE_HOT_OPERAS = "hotOperas";
    public static final String CACHE_OPERAS_BY_CATEGORY = "operasByCategory";

    @Bean
    public CacheManager cacheManager() {
        List<CaffeineCache> caches = Arrays.asList(
                buildCache(CACHE_HOT_OPERAS, 10),
                buildCache(CACHE_OPERAS_BY_CATEGORY, 10)
        );

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(caches);
        return manager;
    }

    private CaffeineCache buildCache(String name, long ttlMinutes) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .expireAfterWrite(ttlMinutes, TimeUnit.MINUTES)
                .maximumSize(200)
                .build());
    }
}
