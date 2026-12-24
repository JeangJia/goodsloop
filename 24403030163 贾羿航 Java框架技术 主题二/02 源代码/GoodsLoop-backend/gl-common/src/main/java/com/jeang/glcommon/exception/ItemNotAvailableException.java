package com.jeang.glcommon.exception;

/**
 * 物品不可用（状态不允许预约）异常
 */
public class ItemNotAvailableException extends BaseException {

    public ItemNotAvailableException(String msg) {
        super(msg);
    }
}
