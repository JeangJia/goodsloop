package com.jeang.glcommon.exception;

/**
 * 预约时段冲突异常
 */
public class ReservationConflictException extends BaseException {

    public ReservationConflictException(String msg) {
        super(msg);
    }
}
