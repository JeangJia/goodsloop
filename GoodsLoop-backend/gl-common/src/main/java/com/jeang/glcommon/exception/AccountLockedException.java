package com.jeang.glcommon.exception;

/**
 * 账号被禁用异常
 */
public class AccountLockedException extends BaseException {

    public AccountLockedException(String msg) {
        super(msg);
    }
}
