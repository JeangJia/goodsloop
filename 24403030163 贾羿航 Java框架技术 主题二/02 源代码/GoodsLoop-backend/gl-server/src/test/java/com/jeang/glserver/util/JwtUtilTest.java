package com.jeang.glserver.util;

import com.jeang.glcommon.constant.JwtClaimsConstant;
import com.jeang.glcommon.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 工具单元测试
 */
class JwtUtilTest {

    private static final String SECRET = "goodsloop-test";

    @Test
    @DisplayName("生成的令牌可正确解析出用户信息")
    void createAndParseToken() {
        String token = JwtUtil.createJWT(SECRET, 60_000L, Map.of(
                JwtClaimsConstant.USER_ID, 12L,
                JwtClaimsConstant.ROLE, "STUDENT"));

        Claims claims = JwtUtil.parseJWT(SECRET, token);
        assertEquals("12", claims.get(JwtClaimsConstant.USER_ID).toString());
        assertEquals("STUDENT", claims.get(JwtClaimsConstant.ROLE).toString());
    }

    @Test
    @DisplayName("过期令牌解析失败")
    void expiredTokenThrows() {
        String token = JwtUtil.createJWT(SECRET, -1_000L, Map.of(JwtClaimsConstant.USER_ID, 1L));
        assertThrows(ExpiredJwtException.class, () -> JwtUtil.parseJWT(SECRET, token));
    }

    @Test
    @DisplayName("使用错误秘钥解析令牌失败")
    void wrongSecretThrows() {
        String token = JwtUtil.createJWT(SECRET, 60_000L, Map.of(JwtClaimsConstant.USER_ID, 1L));
        assertThrows(Exception.class, () -> JwtUtil.parseJWT("another-secret", token));
    }
}
