package com.jeang.glserver.interceptor;

import com.jeang.glcommon.constant.JwtClaimsConstant;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.properties.JwtProperties;
import com.jeang.glcommon.utils.JwtUtil;
import com.jeang.glpojo.entity.User;
import com.jeang.glserver.mapper.UserMapper;
import com.jeang.glserver.security.TokenBlacklist;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 令牌校验拦截器
 */
@Component
@Slf4j
public class JwtTokenInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TokenBlacklist tokenBlacklist;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String token = request.getHeader(jwtProperties.getTokenName());
        if (!StringUtils.hasText(token)) {
            log.debug("请求 {} 未携带令牌", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        if (token.startsWith(BEARER_PREFIX)) {
            token = token.substring(BEARER_PREFIX.length());
        }
        if (tokenBlacklist.isRevoked(token)) {
            log.warn("令牌已退出登录，拒绝访问 {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        try {
            Claims claims = JwtUtil.parseJWT(jwtProperties.getSecretKey(), token);
            Long userId = Long.valueOf(claims.get(JwtClaimsConstant.USER_ID).toString());

            // 每次请求校验账号当前状态，避免禁用后旧令牌继续访问；角色以数据库为准
            User user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                log.warn("账号 {} 不存在或已被禁用，拒绝访问 {}", userId, request.getRequestURI());
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }

            Object versionClaim = claims.get(JwtClaimsConstant.TOKEN_VERSION);
            long tokenVersion = versionClaim == null ? 0L : Long.parseLong(versionClaim.toString());
            int currentVersion = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
            if (tokenVersion != currentVersion) {
                log.warn("账号 {} 令牌版本已失效，请重新登录", userId);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }

            BaseContext.setCurrentId(userId);
            BaseContext.setCurrentRole(user.getRole());
            return true;
        } catch (Exception ex) {
            log.warn("令牌校验失败：{}", ex.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        BaseContext.remove();
    }
}
