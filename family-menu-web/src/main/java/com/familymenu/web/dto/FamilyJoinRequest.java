package com.familymenu.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 通过邀请码加入家庭请求。
 */
@Getter
@Setter
public class FamilyJoinRequest {

    @NotBlank(message = "邀请码不能为空")
    @Size(max = 32, message = "邀请码长度不能超过 32")
    private String inviteCode;
}
