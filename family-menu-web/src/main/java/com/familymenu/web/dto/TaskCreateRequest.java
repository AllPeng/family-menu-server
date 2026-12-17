package com.familymenu.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 发布家庭任务请求。
 */
@Getter
@Setter
public class TaskCreateRequest {

    /**
     * 任务类型：COOKING 做菜，SHOPPING 采购
     */
    @NotBlank(message = "任务类型不能为空")
    private String taskType;

    /**
     * 任务标题，做菜任务关联菜谱时可为空并默认取菜谱名称
     */
    @Size(max = 100, message = "任务标题不能超过 100 个字符")
    private String title;

    /**
     * 备注
     */
    @Size(max = 500, message = "任务备注不能超过 500 个字符")
    private String remark;

    /**
     * 关联菜谱ID（做菜任务可选）
     */
    private Long recipeId;
}
