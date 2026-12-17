package com.familymenu.web.vo;

import com.familymenu.business.user.entity.User;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 用户信息视图对象（不包含密码等敏感字段）。
 */
@Getter
public class UserVo {

    private final Long id;

    /**
     * 登录方式：WECHAT 微信小程序登录，ACCOUNT 后台账号密码登录
     */
    private final String loginType;

    private final String username;

    private final String nickname;

    private final String avatar;

    private final String phone;

    /**
     * 系统角色：ADMIN 管理员，USER 普通用户
     */
    private final String role;

    /**
     * 状态：1正常，0禁用
     */
    private final Integer status;

    private final LocalDateTime lastLoginAt;

    private final LocalDateTime createdAt;

    private UserVo(Long id, String loginType, String username, String nickname, String avatar, String phone,
                   String role, Integer status, LocalDateTime lastLoginAt, LocalDateTime createdAt) {
        this.id = id;
        this.loginType = loginType;
        this.username = username;
        this.nickname = nickname;
        this.avatar = avatar;
        this.phone = phone;
        this.role = role;
        this.status = status;
        this.lastLoginAt = lastLoginAt;
        this.createdAt = createdAt;
    }

    public static UserVo from(User user) {
        return new UserVo(
                user.getId(),
                resolveLoginType(user),
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt());
    }

    /**
     * 根据用户是否绑定微信 openid 判断登录方式，微信用户没有登录账号与密码。
     */
    private static String resolveLoginType(User user) {
        return user.getOpenid() != null && !user.getOpenid().isBlank() ? "WECHAT" : "ACCOUNT";
    }
}
