package com.mes.common.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // ========== 通用错误码 (10000-19999) ==========
    SUCCESS(0, "success"),
    PARAM_INVALID(10000, "请求参数校验失败"),
    BIZ_RULE_ERROR(10001, "业务规则不允许此操作"),
    RESOURCE_NOT_FOUND(10002, "请求的资源不存在"),
    RESOURCE_EXISTS(10003, "资源已存在"),
    NO_PERMISSION(10004, "无操作权限"),
    AUTH_FAILED(10005, "认证失败，Token无效或过期"),

    // ========== 工单相关 (20000-20999) ==========
    WO_STATUS_INVALID(20001, "工单状态不允许此操作"),
    WO_QTY_EXCEED(20002, "报工数量超过计划数量上限"),
    WO_ALREADY_CLOSED(20003, "工单已关闭，不可操作"),
    WO_CANCELLED(20004, "工单已取消，不可操作"),
    WO_LINE_OCCUPIED(20005, "同一产线已有生产中工单"),
    WO_NO_REPORT(20006, "工单没有报工记录，不可完工"),

    // ========== 报工相关 (21000-21999) ==========
    REPORT_DUP_SUBMIT(21001, "重复提交，请勿多次点击"),
    REPORT_QTY_INVALID(21002, "良品与不良数量之和不等于报工总数"),
    REPORT_WO_NOT_IN_PROCESS(21003, "工单不在生产中状态，不可报工"),
    REPORT_OP_SEQ_INVALID(21004, "工序顺序错误：请先完成前序工序的报工"),
    REPORT_OP_NOT_CURRENT(21005, "当前工序不是该工序，请按工艺路线顺序报工"),

    // ========== 质量相关 (22000-22999) ==========
    DEFECT_QTY_EXCEED(22001, "不良数量超过报工不良数"),
    DEFECT_CODE_INVALID(22002, "不良代码无效"),

    // ========== 异常相关 (23000-23999) ==========
    EXCEPTION_ALREADY_CLOSED(23001, "异常已关闭"),
    EXCEPTION_TIMEOUT(23002, "异常已超时"),

    // ========== 系统错误 (90000-99999) ==========
    SYSTEM_ERROR(90000, "系统内部错误"),
    DB_ERROR(90001, "数据库异常"),
    RATE_LIMIT(90002, "请求频率过高");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}