package com.xiqu.xiquplatform.interceptor;

import com.xiqu.xiquplatform.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.List;

/**
 * JWT 拦截器
 * 用于验证请求中的 JWT Token
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 不需要验证 Token 的路径列表
     */
    private static final List<String> EXCLUDED_PATHS = Arrays.asList(
            "/api/user/login",
            "/api/user/register",
            "/api/test",
            "/api/opera"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 CORS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String requestUri = request.getRequestURI();

        // 检查是否为排除路径
        for (String excludedPath : EXCLUDED_PATHS) {
            if (requestUri.startsWith(excludedPath)) {
                return true;
            }
        }

        // 获取 Authorization 头
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"未登录或 Token 无效\"}");
            return false;
        }

        // 提取 Token
        String token = authorization.substring(7);

        try {
            // 解析 Token
            Long userId = jwtUtil.getUserIdFromToken(token);

            // 将用户信息存入请求属性，供后续 Controller / AOP 使用
            request.setAttribute("userId", userId);
            request.setAttribute("username", jwtUtil.getUsernameFromToken(token));
            request.setAttribute("role", jwtUtil.getRoleFromToken(token));

            return true;
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"Token 已过期或无效\"}");
            return false;
        }
    }
}
