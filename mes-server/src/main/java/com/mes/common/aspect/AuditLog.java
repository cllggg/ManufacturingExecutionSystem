package com.mes.common.aspect;

import java.lang.annotation.*;

/**
 * 操作审计日志注解
 * 标注在需要记录审计日志的 Service 方法上
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {

    /** 操作描述，如 "创建工单"、"报工提交" */
    String action();

    /** 所属模块，如 "工单管理"、"报工管理"、"质量管理"、"异常管理" */
    String module();

    /** 业务类型，如 "work_order"、"report"、"defect"、"exception" */
    String businessType();
}