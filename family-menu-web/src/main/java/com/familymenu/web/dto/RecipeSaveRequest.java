package com.familymenu.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 新增/编辑菜谱请求（含步骤与食材）。
 */
@Getter
@Setter
public class RecipeSaveRequest {

    @NotNull(message = "所属菜品不能为空")
    private Long dishId;

    @NotBlank(message = "菜谱名称不能为空")
    @Size(max = 100, message = "菜谱名称长度不能超过 100")
    private String name;

    @Size(max = 1000, message = "菜谱简介长度不能超过 1000")
    private String description;

    /**
     * 难度：1简单，2中等，3困难
     */
    @Min(value = 1, message = "难度值不合法")
    @Max(value = 3, message = "难度值不合法")
    private Integer difficulty;

    @Min(value = 0, message = "准备时间不能小于 0")
    private Integer prepTime;

    @Min(value = 0, message = "烹饪时间不能小于 0")
    private Integer cookTime;

    @Min(value = 1, message = "标准份数至少为 1")
    private Integer baseServings;

    /**
     * 状态：0草稿，1已发布，2已下架
     */
    @Min(value = 0, message = "状态值不合法")
    @Max(value = 2, message = "状态值不合法")
    private Integer status;

    @Min(value = 0, message = "排序值不能小于 0")
    private Integer sort;

    @Valid
    private List<StepRequest> steps;

    @Valid
    private List<IngredientRequest> ingredients;

    /**
     * 菜谱步骤请求。
     */
    @Getter
    @Setter
    public static class StepRequest {

        @Size(max = 100, message = "步骤标题长度不能超过 100")
        private String title;

        @NotBlank(message = "步骤说明不能为空")
        private String content;

        @Min(value = 0, message = "步骤耗时不能小于 0")
        private Integer duration;

        @Size(max = 500, message = "步骤图片地址长度不能超过 500")
        private String imageUrl;
    }

    /**
     * 菜谱食材请求。
     */
    @Getter
    @Setter
    public static class IngredientRequest {

        @NotBlank(message = "食材名称不能为空")
        @Size(max = 100, message = "食材名称长度不能超过 100")
        private String ingredientName;

        @Size(max = 100, message = "标准食材名称长度不能超过 100")
        private String ingredientKey;

        @DecimalMin(value = "0", message = "食材用量不能小于 0")
        private BigDecimal amount;

        @NotBlank(message = "食材单位不能为空")
        @Size(max = 20, message = "食材单位长度不能超过 20")
        private String unit;

        /**
         * 是否必需：1是，0否
         */
        @Min(value = 0, message = "是否必需取值不合法")
        @Max(value = 1, message = "是否必需取值不合法")
        private Integer isEssential;

        @Size(max = 255, message = "食材备注长度不能超过 255")
        private String remark;
    }
}
