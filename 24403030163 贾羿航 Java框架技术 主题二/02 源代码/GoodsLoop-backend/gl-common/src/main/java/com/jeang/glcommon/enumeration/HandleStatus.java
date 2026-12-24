package com.jeang.glcommon.enumeration;

/**
 * 异常处理状态
 */
public enum HandleStatus {

    PENDING(0, "待处理"),
    HANDLED(1, "已处理");

    private final int code;

    private final String desc;

    HandleStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static HandleStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (HandleStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

    public static String descOf(Integer code) {
        HandleStatus status = of(code);
        return status == null ? "未知" : status.desc;
    }
}
