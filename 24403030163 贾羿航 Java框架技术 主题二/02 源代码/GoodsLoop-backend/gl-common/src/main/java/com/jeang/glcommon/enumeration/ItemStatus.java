package com.jeang.glcommon.enumeration;

/**
 * 物品状态
 */
public enum ItemStatus {

    PENDING(0, "待审核"),
    AVAILABLE(1, "可借"),
    LENT(2, "借出中"),
    OFF_SHELF(3, "已下架"),
    REJECTED(4, "已驳回");

    private final int code;

    private final String desc;

    ItemStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static ItemStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ItemStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

    public static String descOf(Integer code) {
        ItemStatus status = of(code);
        return status == null ? "未知" : status.desc;
    }
}
