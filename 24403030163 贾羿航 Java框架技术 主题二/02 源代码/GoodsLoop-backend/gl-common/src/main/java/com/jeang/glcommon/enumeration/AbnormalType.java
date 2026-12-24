package com.jeang.glcommon.enumeration;

/**
 * 异常类型
 */
public enum AbnormalType {

    DAMAGED(1, "损坏"),
    LOST(2, "丢失"),
    OVERDUE(3, "逾期"),
    OTHER(4, "其他");

    private final int code;

    private final String desc;

    AbnormalType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static AbnormalType of(Integer code) {
        if (code == null) {
            return null;
        }
        for (AbnormalType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }

    public static String descOf(Integer code) {
        AbnormalType type = of(code);
        return type == null ? "未知" : type.desc;
    }
}
