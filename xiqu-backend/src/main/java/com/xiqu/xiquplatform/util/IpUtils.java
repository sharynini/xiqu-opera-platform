package com.xiqu.xiquplatform.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

import java.net.InetAddress;

/**
 * 客户端 IP 工具
 *
 * 安全说明：X-Forwarded-For / X-Real-IP 请求头可以被客户端任意伪造。
 * 因此只有当请求的直接来源（TCP 连接的对端）是"可信代理"——
 * 本机回环地址或内网地址（自己部署的 Nginx、Docker 网络、Vite 开发代理）时，
 * 才读取代理头；公网直连请求一律使用连接对端地址，避免伪造 IP 绕过限流。
 */
public final class IpUtils {

    private IpUtils() {
    }

    /**
     * 获取客户端真实 IP
     */
    public static String getClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (!isTrustedProxy(remoteAddr)) {
            return remoteAddr;
        }

        // 优先使用 X-Real-IP：由我们自己的 Nginx 以 $remote_addr 覆盖写入，客户端无法篡改
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }

        // 其次取 X-Forwarded-For 的最后一个地址（由最近一层可信代理追加，最左侧的值可被伪造）
        String xff = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xff)) {
            String[] parts = xff.split(",");
            return parts[parts.length - 1].trim();
        }
        return remoteAddr;
    }

    /**
     * 判断连接对端是否为可信代理（回环地址或内网地址）
     */
    static boolean isTrustedProxy(String addr) {
        if (!StringUtils.hasText(addr)) {
            return false;
        }
        // 只接受 IP 字面量，避免触发 DNS 解析
        if (!addr.matches("[0-9a-fA-F:.]+")) {
            return false;
        }
        try {
            InetAddress ip = InetAddress.getByName(addr);
            return ip.isLoopbackAddress() || ip.isSiteLocalAddress();
        } catch (Exception e) {
            return false;
        }
    }
}
