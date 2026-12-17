package com.familymenu.web.vo;

import lombok.Getter;

/**
 * 头像上传结果视图对象。
 */
@Getter
public class AvatarVo {

    /**
     * 头像可访问地址
     */
    private final String url;

    public AvatarVo(String url) {
        this.url = url;
    }
}
