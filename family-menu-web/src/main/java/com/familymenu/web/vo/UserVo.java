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

    private UserVo(Long id, String username, String nickname, String avatar, String phone,
                   String role, Integer status, LocalDateTime lastLoginAt, LocalDateTime createdAt) {
        this.id = id;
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
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt());
    }
}
