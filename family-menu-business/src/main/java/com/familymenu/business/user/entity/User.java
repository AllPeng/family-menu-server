package com.familymenu.business.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户实体，对应表 sys_user。
 */
@Getter
@Setter
@TableName("sys_user")
public class User {

    /**
     * 状态：正常
     */
    public static final int STATUS_ENABLED = 1;

    /**
     * 系统角色：管理员
     */
    public static final String ROLE_ADMIN = "ADMIN";

    /**
     * 系统角色：普通用户
     */
    public static final String ROLE_USER = "USER";

    /**
     * 用户 ID（雪花算法生成）
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 登录账号
     */
    private String username;

    /**
     * 密码哈希（BCrypt）
     */
    private String password;

    /**
     * 用户昵称
     */
    private String nickname;

    /**
     * 头像地址
     */
    private String avatar;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 系统角色：ADMIN 管理员，USER 普通用户
     */
    private String role;

    /**
     * 微信小程序 openid（微信登录用户使用）
     */
    private String openid;

    /**
     * 微信开放平台 unionid（可选，多个微信应用打通时返回）
     */
    private String unionid;

    /**
     * 当前家庭ID（小程序当前上下文，可为空）
     */
    private Long currentFamilyId;

    /**
     * 状态：1正常，0禁用
     */
    private Integer status;

    /**
     * 最近登录时间
     */
    private LocalDateTime lastLoginAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除：0正常，1删除
     */
    @TableLogic
    private Integer deleted;
}
