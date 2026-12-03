package com.jeang.glserver.util;

import com.jeang.glcommon.utils.DigestUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * 密码摘要单元测试
 */
class DigestUtilTest {

    @Test
    @DisplayName("123456 的 MD5 与初始化数据一致")
    void md5MatchesSeedData() {
        assertEquals("e10adc3949ba59abbe56e057f20f883e", DigestUtil.md5("123456"));
    }

    @Test
    @DisplayName("不同密码摘要不同")
    void differentPasswordDifferentDigest() {
        assertNotEquals(DigestUtil.md5("123456"), DigestUtil.md5("1234567"));
    }
}
