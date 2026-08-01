package com.lawyus.chatweb.entity;

public enum ContactStatus {
    DELETED(0, "已删除"),
    ACTIVE(1, "正常"),
    PENDING(2, "待确认");

    private final int code;
    private final String description;

    ContactStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static ContactStatus fromCode(int code) {
        for (ContactStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的联系人状态码: " + code);
    }
}