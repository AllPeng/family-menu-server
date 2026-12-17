package com.familymenu.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 小程序端更新个人资料请求（头像昵称填写 + 手动绑定手机号）。
 */
@Getter
@Setter
public class UserProfileUpdateRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过 50")
    private String nickname;

    @Size(max = 500, message = "头像地址长度不能超过 500")
    private String avatar;

    /**
     * 手机号：null 不修改，空字符串解除绑定，非空需为 11 位手机号
     */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
