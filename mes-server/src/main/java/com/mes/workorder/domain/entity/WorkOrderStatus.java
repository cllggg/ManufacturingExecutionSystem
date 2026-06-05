package com.mes.workorder.domain.entity;

import lombok.Getter;

@Getter
public enum WorkOrderStatus {

    DRAFT("draft", "草稿"),
    RELEASED("released", "已下发"),
    IN_PROCESS("in_process", "生产中"),
    PAUSED("paused", "已暂停"),
    COMPLETED("completed", "已完工"),
    CLOSED("closed", "已关闭"),
    CANCELLED("cancelled", "已取消");

    private final String code;
    private final String label;

    WorkOrderStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static WorkOrderStatus fromCode(String code) {
        for (WorkOrderStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown WorkOrderStatus: " + code);
    }
}