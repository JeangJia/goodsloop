package com.jeang.glserver.interceptor;

import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理端角色校验拦截器，仅允许 ADMIN 访问 /admin/**
 */
@Component
@Slf4j
public class AdminRoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        if (UserRole.isAdmin(BaseContext.getCurrentRole())) {
            return true;
        }
        log.warn("用户 {} 尝试访问管理端接口 {}", BaseContext.getCurrentId(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }
}
