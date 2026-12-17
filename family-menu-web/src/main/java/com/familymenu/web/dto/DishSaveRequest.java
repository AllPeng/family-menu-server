package com.familymenu.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 新增/编辑菜品请求。
 */
@Getter
@Setter
public class DishSaveRequest {

    @NotBlank(message = "菜品名称不能为空")
    @Size(max = 100, message = "菜品名称长度不能超过 100")
    private String name;

    @Size(max = 50, message = "菜品分类长度不能超过 50")
    private String category;

    @Size(max = 500, message = "菜品简介长度不能超过 500")
    private String description;

    @Size(max = 500, message = "封面地址长度不能超过 500")
    private String coverUrl;

    @Min(value = 0, message = "排序值不能小于 0")
    private Integer sort;

    /**
     * 状态：0下架，1上架
     */
    @Min(value = 0, message = "状态值不合法")
    @Max(value = 1, message = "状态值不合法")
    private Integer status;
}
