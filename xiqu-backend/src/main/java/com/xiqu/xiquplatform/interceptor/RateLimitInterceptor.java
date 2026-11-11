package com.xiqu.xiquplatform.interceptor;

import com.xiqu.xiquplatform.util.IpUtils;
import com.xiqu.xiquplatform.util.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * 接口限流拦截器
 * 针对易被滥用的高成本接口（AI 问答、登录、注册）按客户端 IP 限流
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    @Autowired
    private RateLimiter rateLimiter;

    @Value("${app.rate-limit.ai-chat-per-minute:10}")
    private int aiChatPerMinute;

    @Value("${app.rate-limit.login-per-minute:10}")
    private int loginPerMinute;

    @Value("${app.rate-limit.register-per-hour:20}")
    private int registerPerHour;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        String ip = IpUtils.getClientIp(request);

        Boolean allowed = null;
        if (uri.startsWith("/api/ai/chat") || uri.startsWith("/api/ai/stream")) {
            allowed = rateLimiter.tryAcquire("ai:" + ip, aiChatPerMinute, Duration.ofMinutes(1));
        } else if (uri.equals("/api/user/login")) {
            allowed = rateLimiter.tryAcquire("login:" + ip, loginPerMinute, Duration.ofMinutes(1));
        } else if (uri.equals("/api/user/register")) {
            allowed = rateLimiter.tryAcquire("register:" + ip, registerPerHour, Duration.ofHours(1));
        }

        if (allowed != null && !allowed) {
            log.warn("触发限流: {} from {}", uri, ip);
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"请求过于频繁，请稍后再试\"}");
            return false;
        }
        return true;
    }
}
