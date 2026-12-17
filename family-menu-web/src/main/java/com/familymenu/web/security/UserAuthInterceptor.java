package com.familymenu.web.security;

import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import com.familymenu.common.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 普通登录用户接口拦截器（小程序端接口）。
 * <p>
 * 在 {@link JwtAuthInterceptor} 完成令牌认证之后执行，校验当前用户存在且状态正常，不限制角色；
 * 与仅允许 ADMIN 访问的 {@link AdminAuthInterceptor} 区分。
 */
@Component
public class UserAuthInterceptor implements HandlerInterceptor {

    private final UserService userService;

    public UserAuthInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        Long userId = UserContext.getUserId();
        User user = userId == null ? null : userService.getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!Integer.valueOf(User.STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        return true;
    }
}
