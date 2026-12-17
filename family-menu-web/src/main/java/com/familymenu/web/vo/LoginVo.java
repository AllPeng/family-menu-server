package com.familymenu.web.vo;

import lombok.Getter;

/**
 * 登录结果视图对象。
 */
@Getter
public class LoginVo {

    private static final String TOKEN_TYPE_BEARER = "Bearer";

    private final String token;

    private final String tokenType;

    private final UserVo user;

    public LoginVo(String token, UserVo user) {
        this.token = token;
        this.tokenType = TOKEN_TYPE_BEARER;
        this.user = user;
    }
}
