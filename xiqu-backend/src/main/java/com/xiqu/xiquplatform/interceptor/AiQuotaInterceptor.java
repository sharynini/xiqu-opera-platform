package com.xiqu.xiquplatform.interceptor;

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
 * AI 问答用户级配额拦截器
 * 在 JWT 拦截器之后执行，按登录用户限制调用频率与每日总次数，
 * 防止单个账号刷接口消耗 DeepSeek 额度（IP 维度限流由 RateLimitInterceptor 负责）。
 */
@Component
public class AiQuotaInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AiQuotaInterceptor.class);

    @Autowired
    private RateLimiter rateLimiter;

    @Value("${app.rate-limit.ai-chat-per-user-minute:5}")
    private int perUserPerMinute;

    @Value("${app.rate-limit.ai-chat-per-user-day:100}")
    private int perUserPerDay;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        Object userId = request.getAttribute("userId");
        if (userId == null) {
            // 正常情况下 JWT 拦截器已拦截未登录请求，这里兜底
            return reject(response, 401, "请先登录后再使用 AI 问答");
        }

        if (!rateLimiter.tryAcquire("ai-user-min:" + userId, perUserPerMinute, Duration.ofMinutes(1))) {
            log.warn("AI 用户分钟配额触发: userId={}", userId);
            return reject(response, 429, "提问太快了，请稍等一分钟再试");
        }
        if (!rateLimiter.tryAcquire("ai-user-day:" + userId, perUserPerDay, Duration.ofDays(1))) {
            log.warn("AI 用户每日配额触发: userId={}", userId);
            return reject(response, 429, "今日 AI 问答次数已用完，明天再来吧");
        }
        return true;
    }

    private boolean reject(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
        return false;
    }
}
