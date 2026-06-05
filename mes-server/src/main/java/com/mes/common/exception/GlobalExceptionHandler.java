package com.mes.common.exception;

import cn.hutool.core.util.IdUtil;
import com.mes.common.response.R;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public R<Void> handleBizException(BizException e, HttpServletRequest request) {
        String traceId = IdUtil.fastSimpleUUID();
        log.warn("[{}] BizException: code={}, message={}", traceId, e.getCode(), e.getMessage());
        return R.<Void>failed(e.getCode(), e.getMessage()).traceId(traceId);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        String traceId = IdUtil.fastSimpleUUID();
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("[{}] Validation failed: {}", traceId, msg);
        return R.<Void>failed(10000, msg).traceId(traceId);
    }

    @ExceptionHandler(BindException.class)
    public R<Void> handleBind(BindException e, HttpServletRequest request) {
        String traceId = IdUtil.fastSimpleUUID();
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return R.<Void>failed(10000, msg).traceId(traceId);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public R<Void> handleAccessDenied(org.springframework.security.access.AccessDeniedException e) {
        String traceId = IdUtil.fastSimpleUUID();
        log.warn("[{}] Access denied: {}", traceId, e.getMessage());
        return R.<Void>failed(40300, "权限不足，拒绝访问").traceId(traceId);
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public R<Void> handleNoResource(org.springframework.web.servlet.resource.NoResourceFoundException e) {
        return R.<Void>failed(40400, "资源不存在: " + e.getResourcePath()).traceId(IdUtil.fastSimpleUUID());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<Void> handleException(Exception e, HttpServletRequest request) {
        String traceId = IdUtil.fastSimpleUUID();
        log.error("[{}] System error: {}", traceId, e.getMessage(), e);
        return R.<Void>failed(90000, "系统内部错误，请联系管理员").traceId(traceId);
    }
}