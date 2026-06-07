package com.mes.common.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mes.system.domain.entity.AuditLogEntity;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 审计日志切面
 * 拦截所有标注 @AuditLog 的方法，记录操作日志到 audit_log 表
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long startTime = System.currentTimeMillis();

        String result = "success";
        String errorMessage = null;
        Object returnValue;

        try {
            returnValue = joinPoint.proceed();
            return returnValue;
        } catch (Exception e) {
            result = "error";
            errorMessage = e.getMessage();
            throw e;
        } finally {
            try {
                long elapsed = System.currentTimeMillis() - startTime;
                saveLog(joinPoint, auditLog, result, errorMessage, elapsed);
            } catch (Exception e) {
                log.error("Failed to save audit log", e);
            }
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, AuditLog auditLog,
                          String result, String errorMessage, long elapsed) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setTenantId("default");
        entity.setAction(auditLog.action());
        entity.setModule(auditLog.module());
        entity.setBusinessType(auditLog.businessType());
        entity.setResult(result);
        entity.setErrorMessage(errorMessage);
        entity.setCreatedTime(LocalDateTime.now());

        // 从请求上下文中提取用户信息和IP
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            entity.setIpAddress(getClientIp(request));
            entity.setUserAgent(request.getHeader("User-Agent"));

            // 从请求属性或header提取当前用户（由JWT过滤器设置）
            Object userIdAttr = request.getAttribute("currentUserId");
            Object usernameAttr = request.getAttribute("currentUsername");
            if (userIdAttr instanceof Long userId) {
                entity.setUserId(userId);
            }
            if (usernameAttr instanceof String username) {
                entity.setUsername(username);
            }
        }

        // 提取方法参数中的业务ID
        Object[] args = joinPoint.getArgs();
        if (args.length > 0) {
            extractBusinessId(joinPoint, args, entity);
        }

        // 保存耗时(slow query threshold > 5s)
        if (elapsed > 5000) {
            log.warn("Slow audit: action={}, elapsed={}ms", auditLog.action(), elapsed);
        }

        auditLogMapper.insert(entity);
    }

    private void extractBusinessId(ProceedingJoinPoint joinPoint, Object[] args, AuditLogEntity entity) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] paramNames = signature.getParameterNames();
        if (paramNames == null) return;

        for (int i = 0; i < paramNames.length && i < args.length; i++) {
            if (args[i] == null) continue;
            String name = paramNames[i];
            // 常见业务ID参数名
            if ("id".equals(name) || "workOrderId".equals(name)
                    || "exceptionId".equals(name) || "defectId".equals(name)) {
                entity.setBusinessId(String.valueOf(args[i]));
            }
            if ("workOrderNo".equals(name) || "exceptionNo".equals(name)
                    || "reportNo".equals(name)) {
                entity.setBusinessNo(String.valueOf(args[i]));
            }
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}