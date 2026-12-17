package com.familymenu.business.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 每日菜单实体，对应表 biz_menu（物理删除）。
 */
@Getter
@Setter
@TableName("biz_menu")
public class Menu {

    /**
     * 用餐时段：早餐
     */
    public static final String MEAL_BREAKFAST = "BREAKFAST";

    /**
     * 用餐时段：午餐
     */
    public static final String MEAL_LUNCH = "LUNCH";

    /**
     * 用餐时段：晚餐
     */
    public static final String MEAL_DINNER = "DINNER";

    /**
     * 状态：草稿
     */
    public static final int STATUS_DRAFT = 0;

    /**
     * 状态：已提交
     */
    public static final int STATUS_SUBMITTED = 1;

    /**
     * 状态：已确认
     */
    public static final int STATUS_CONFIRMED = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 家庭ID
     */
    private Long familyId;

    /**
     * 用餐日期
     */
    private LocalDate menuDate;

    /**
     * 用餐时段：BREAKFAST/LUNCH/DINNER
     */
    private String mealType;

    /**
     * 状态：0草稿，1已提交，2已确认
     */
    private Integer status;

    /**
     * 创建人ID
     */
    private Long creatorId;

    /**
     * 确认人ID
     */
    private Long confirmerId;

    /**
     * 确认时间
     */
    private LocalDateTime confirmedAt;

    /**
     * 备注
     */
    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
