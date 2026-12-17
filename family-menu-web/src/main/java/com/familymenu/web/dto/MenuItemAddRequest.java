package com.familymenu.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * 向菜单添加菜品请求。
 */
@Getter
@Setter
public class MenuItemAddRequest {

    @NotNull(message = "用餐日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate menuDate;

    @NotBlank(message = "用餐时段不能为空")
    private String mealType;

    @NotNull(message = "菜谱不能为空")
    private Long recipeId;

    @Min(value = 1, message = "份数需在 1-50 之间")
    @Max(value = 50, message = "份数需在 1-50 之间")
    private Integer servings;

    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;
}
