package com.jeang.glcommon.enumeration;

/**
 * 借用记录状态，集中承载合法状态流转判断
 */
public enum BorrowStatus {

    PENDING(0, "待借出"),
    BORROWED(1, "借用中"),
    RETURNED(2, "已归还"),
    CANCELLED(3, "已取消"),
    REJECTED(4, "已驳回"),
    RETURN_REQUESTED(5, "待确认归还");

    private final int code;

    private final String desc;

    BorrowStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static BorrowStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (BorrowStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

    public static String descOf(Integer code) {
        BorrowStatus status = of(code);
        return status == null ? "未知" : status.desc;
    }

    /**
     * 是否为占用物品时段的有效状态
     */
    public boolean isActive() {
        return this == PENDING || this == BORROWED || this == RETURN_REQUESTED;
    }

    public boolean canCancel() {
        return this == PENDING;
    }

    public boolean canLend() {
        return this == PENDING;
    }

    public boolean canRequestReturn() {
        return this == BORROWED;
    }

    public boolean canConfirmReturn() {
        return this == RETURN_REQUESTED;
    }

    public boolean canReject() {
        return this == PENDING;
    }

    /**
     * 状态流转是否合法
     */
    public boolean canTransitTo(BorrowStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == BORROWED || target == CANCELLED || target == REJECTED;
            case BORROWED -> target == RETURN_REQUESTED;
            case RETURN_REQUESTED -> target == RETURNED;
            case RETURNED, CANCELLED, REJECTED -> false;
        };
    }
}
