package com.familymenu.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 微信小程序登录请求。
 */
@Getter
@Setter
public class WxLoginRequest {

    /**
     * wx.login 获取的临时登录凭证
     */
    @NotBlank(message = "登录凭证不能为空")
    @Size(max = 128, message = "登录凭证长度不能超过 128")
    private String code;

    /**
     * 微信昵称（可选）
     */
    @Size(max = 50, message = "昵称长度不能超过 50")
    private String nickname;

    /**
     * 微信头像地址（可选）
     */
    @Size(max = 500, message = "头像地址长度不能超过 500")
    private String avatarUrl;
}
