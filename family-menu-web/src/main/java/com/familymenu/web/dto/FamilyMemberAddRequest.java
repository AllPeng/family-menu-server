package com.familymenu.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 添加家庭成员请求。
 */
@Getter
@Setter
public class FamilyMemberAddRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;
}
