package com.familymenu.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 创建家庭请求。
 */
@Getter
@Setter
public class FamilyCreateRequest {

    @NotBlank(message = "家庭名称不能为空")
    @Size(max = 100, message = "家庭名称长度不能超过 100")
    private String familyName;
}
