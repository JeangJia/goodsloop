package com.jeang.glserver.service;

import com.jeang.glcommon.properties.JwtProperties;
import com.jeang.glserver.security.TokenBlacklist;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 登录令牌辅助服务
 */
@Service
public class AuthTokenService {

    private static final String BEARER_PREFIX = "Bearer ";

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private TokenBlacklist tokenBlacklist;

    /**
     * 注销当前请求携带的令牌
     */
    public void revokeCurrentToken(HttpServletRequest request) {
        String token = request.getHeader(jwtProperties.getTokenName());
        if (!StringUtils.hasText(token)) {
            return;
        }
        if (token.startsWith(BEARER_PREFIX)) {
            token = token.substring(BEARER_PREFIX.length());
        }
        tokenBlacklist.revoke(token, jwtProperties.getTtl());
    }
}
