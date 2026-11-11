package com.xiqu.xiquplatform.aspect;

import com.xiqu.xiquplatform.entity.AdminAuditLog;
import com.xiqu.xiquplatform.mapper.AdminAuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/**
 * 管理后台操作审计切面
 * <p>
 * 拦截 AdminController 所有公开方法，在方法成功或抛出异常后
 * 将操作信息异步写入 admin_audit_log 表。
 * 审计表写失败不影响主业务流程（catch 后仅打 warn）。
 */
@Aspect
@Component
public class AdminAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AdminAuditAspect.class);

    @Autowired
    private AdminAuditLogMapper auditMapper;

    @Around("execution(* com.xiqu.xiquplatform.controller.AdminController.*(..))")
    public Object audit(ProceedingJoinPoint pjp) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        // 从 request attribute 取操作人（JwtInterceptor 已放入）
        Long adminId = request != null ? (Long) request.getAttribute("userId") : null;
        String adminName = request != null ? (String) request.getAttribute("username") : null;
        String method = request != null ? request.getMethod() : null;
        String path = request != null ? request.getRequestURI() : ((MethodSignature) pjp.getSignature()).getName();

        long start = System.currentTimeMillis();
        boolean success = true;
        String errorMessage = null;

        try {
            return pjp.proceed();
        } catch (Throwable t) {
            success = false;
            errorMessage = t.getMessage();
            throw t;
        } finally {
            long duration = System.currentTimeMillis() - start;
            AdminAuditLog audit = new AdminAuditLog();
            audit.setAdminId(adminId);
            audit.setAdminName(adminName);
            audit.setMethod(method);
            audit.setPath(path);
            audit.setDuration(duration);
            audit.setSuccess(success);
            audit.setErrorMessage(errorMessage != null && errorMessage.length() > 200
                    ? errorMessage.substring(0, 200) : errorMessage);
            audit.setCreatedAt(LocalDateTime.now());

            try {
                auditMapper.insert(audit);
            } catch (Exception e) {
                log.warn("审计日志写入失败: {}", e.getMessage());
            }
        }
    }
}
