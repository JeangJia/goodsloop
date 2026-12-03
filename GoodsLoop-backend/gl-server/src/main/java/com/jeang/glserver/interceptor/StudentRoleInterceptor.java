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
 * 用户端角色校验拦截器，仅允许 STUDENT 访问 /user/**
 */
@Component
@Slf4j
public class StudentRoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        if (UserRole.STUDENT.getCode().equalsIgnoreCase(BaseContext.getCurrentRole())) {
            return true;
        }
        log.warn("账号 {} 尝试访问用户端接口 {}", BaseContext.getCurrentId(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }
}
