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
 * 管理端角色校验拦截器：
 * ADMIN 可访问全部 /admin/**；HANDOVER 仅可访问物品审核、交接工作台、统计看板及其依赖的查询接口。
 */
@Component
@Slf4j
public class AdminRoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String role = BaseContext.getCurrentRole();
        if (UserRole.isAdmin(role)) {
            return true;
        }
        if (UserRole.isHandover(role) && isHandoverAllowed(request)) {
            return true;
        }
        log.warn("用户 {} 尝试访问管理端接口 {}", BaseContext.getCurrentId(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }

    private boolean isHandoverAllowed(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if (uri.startsWith("/admin/auth/")
                || uri.startsWith("/admin/handover/")
                || uri.startsWith("/admin/stat/")) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            return "/admin/item/page".equals(uri)
                    || uri.matches("/admin/item/\\d+")
                    || "/admin/category/list".equals(uri)
                    || "/admin/borrow/page".equals(uri)
                    || "/admin/abnormal/page".equals(uri);
        }
        if ("PUT".equalsIgnoreCase(method)) {
            return "/admin/item/audit".equals(uri);
        }
        return false;
    }
}
