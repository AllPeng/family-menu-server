package com.familymenu.web.wechat;

import lombok.Getter;

/**
 * 微信 code2session 返回的会话身份信息。
 */
@Getter
public class WechatSession {

    /**
     * 小程序用户唯一标识
     */
    private final String openid;

    /**
     * 开放平台统一用户标识，未绑定开放平台时为空
     */
    private final String unionid;

    public WechatSession(String openid, String unionid) {
        this.openid = openid;
        this.unionid = unionid;
    }
}
