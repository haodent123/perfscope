package com.perfscope.server.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.server.entity.AuditLog;
import com.perfscope.server.mapper.AuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);

    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public AuditAspect(AuditLogMapper auditLogMapper, ObjectMapper objectMapper) {
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
    }

    @Around("@within(org.springframework.web.bind.annotation.RestController) && " +
            "!execution(* com.perfscope.server.controller.AuthController.*(..)) && " +
            "!execution(* com.perfscope.server.controller.DashboardController.*(..))")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String action = className.replace("Controller", "").toUpperCase() + ":" + methodName;

        boolean success = true;
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Exception e) {
            success = false;
            throw e;
        } finally {
            try {
                writeAuditLog(action, success);
            } catch (Exception ex) {
                log.error("[Audit] Failed to write audit log", ex);
            }
        }
        return result;
    }

    private void writeAuditLog(String action, boolean success) {
        UserPrincipal user = UserContext.currentUser();
        HttpServletRequest request = getRequest();

        AuditLog audit = new AuditLog();
        audit.setUserId(user != null ? user.getUserId() : null);
        audit.setUsername(user != null ? user.getUsername() : "anonymous");
        audit.setAction(action);
        audit.setResourceType(action.split(":")[0]);
        audit.setSuccess(success ? 1 : 0);
        if (request != null) {
            audit.setClientIp(getClientIp(request));
            audit.setUserAgent(request.getHeader("User-Agent"));
        }
        auditLogMapper.insert(audit);
    }

    private HttpServletRequest getRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attrs).getRequest();
        }
        return null;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        return ip.split(",")[0].trim();
    }
}
