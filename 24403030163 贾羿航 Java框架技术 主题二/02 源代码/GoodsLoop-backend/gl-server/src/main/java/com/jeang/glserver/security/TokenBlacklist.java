package com.jeang.glserver.security;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 已注销令牌黑名单。
 * <p>
 * 无状态 JWT 默认在过期前始终有效，这里在退出登录时记录令牌直至其自然过期，
 * 使退出登录立即生效。单机内存实现，重启后失效。
 */
@Component
public class TokenBlacklist {

    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();

    /**
     * 注销令牌
     *
     * @param token     原始 JWT
     * @param ttlMillis 令牌剩余有效期（毫秒）
     */
    public void revoke(String token, long ttlMillis) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        revokedTokens.put(token, System.currentTimeMillis() + Math.max(ttlMillis, 0L));
        purgeExpired();
    }

    /**
     * 判断令牌是否已注销
     */
    public boolean isRevoked(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        Long expireAt = revokedTokens.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt <= System.currentTimeMillis()) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }

    private void purgeExpired() {
        long now = System.currentTimeMillis();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue() <= now);
    }
}
