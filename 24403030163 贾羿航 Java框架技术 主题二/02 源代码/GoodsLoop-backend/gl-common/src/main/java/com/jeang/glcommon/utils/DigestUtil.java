package com.jeang.glcommon.utils;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * 密码摘要工具
 */
public class DigestUtil {

    private DigestUtil() {
    }

    /**
     * 使用 MD5 对明文密码加密
     *
     * @param rawPassword 明文密码
     * @return 32 位小写 MD5
     */
    public static String md5(String rawPassword) {
        return DigestUtils.md5DigestAsHex(rawPassword.getBytes(StandardCharsets.UTF_8));
    }
}
