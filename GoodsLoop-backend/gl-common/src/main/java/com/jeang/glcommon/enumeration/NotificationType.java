package com.jeang.glcommon.enumeration;

/**
 * 站内通知类型
 */
public enum NotificationType {

    ITEM_AUDIT("ITEM_AUDIT", "物品审核"),
    RESERVATION_CREATED("RESERVATION_CREATED", "新的预约"),
    RESERVATION_CANCELLED("RESERVATION_CANCELLED", "预约取消"),
    RESERVATION_REJECTED("RESERVATION_REJECTED", "预约驳回"),
    BORROW_LENT("BORROW_LENT", "确认借出"),
    RETURN_REQUESTED("RETURN_REQUESTED", "归还待确认"),
    BORROW_RETURNED("BORROW_RETURNED", "确认归还"),
    ABNORMAL_REPORTED("ABNORMAL_REPORTED", "异常登记"),
    ABNORMAL_HANDLED("ABNORMAL_HANDLED", "异常处理"),
    RETURN_REMIND("RETURN_REMIND", "归还提醒"),
    OVERDUE("OVERDUE", "逾期提醒"),
    SYSTEM("SYSTEM", "系统消息");

    private final String code;

    private final String desc;

    NotificationType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static NotificationType of(String code) {
        if (code == null) {
            return null;
        }
        for (NotificationType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    public static String descOf(String code) {
        NotificationType type = of(code);
        return type == null ? "通知" : type.getDesc();
    }
}
