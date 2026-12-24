package com.jeang.glserver.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 退出登录令牌黑名单测试
 */
class TokenBlacklistTest {

    @Test
    @DisplayName("注销后的令牌被识别为已失效")
    void revokedTokenIsInvalid() {
        TokenBlacklist blacklist = new TokenBlacklist();
        blacklist.revoke("token-a", 60_000L);

        assertTrue(blacklist.isRevoked("token-a"));
        assertFalse(blacklist.isRevoked("token-b"));
    }

    @Test
    @DisplayName("已过有效期的黑名单记录自动失效并清理")
    void expiredRecordIsIgnored() {
        TokenBlacklist blacklist = new TokenBlacklist();
        blacklist.revoke("token-c", -1L);

        assertFalse(blacklist.isRevoked("token-c"));
    }
}
