package com.familymenu.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 切换当前家庭请求。
 */
@Getter
@Setter
public class FamilyCurrentRequest {

    @NotNull(message = "家庭ID不能为空")
    private Long familyId;
}
