package com.xiqu.xiquplatform.config;

import com.xiqu.xiquplatform.interceptor.AdminInterceptor;
import com.xiqu.xiquplatform.interceptor.AiQuotaInterceptor;
import com.xiqu.xiquplatform.interceptor.JwtInterceptor;
import com.xiqu.xiquplatform.interceptor.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置类
 * 注册拦截器等配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private AdminInterceptor adminInterceptor;

    @Autowired
    private AiQuotaInterceptor aiQuotaInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 限流拦截器（先于 JWT 执行，避免无效请求消耗资源）
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns(
                        "/api/ai/**",
                        "/api/user/login",
                        "/api/user/register",
                        "/api/user/refresh"
                );

        // 注册 JWT 拦截器
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/user/login",
                        "/api/user/register",
                        "/api/user/captcha",
                        "/api/user/refresh",
                        "/api/test",
                        "/api/opera/**",
                        "/api/like/count"
                );

        // AI 问答用户级配额（在 JWT 之后执行，此时已能拿到 userId）
        registry.addInterceptor(aiQuotaInterceptor)
                .addPathPatterns("/api/ai/chat", "/api/ai/stream");

        // 管理后台鉴权（在 JWT 之后执行，仅 admin 可访问）
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/admin/**");
    }
}
