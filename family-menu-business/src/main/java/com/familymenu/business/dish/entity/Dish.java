package com.familymenu.business.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 菜品实体，对应表 biz_dish。
 */
@Getter
@Setter
@TableName("biz_dish")
public class Dish {

    /**
     * 状态：下架
     */
    public static final int STATUS_OFF_SHELF = 0;

    /**
     * 状态：上架
     */
    public static final int STATUS_ON_SHELF = 1;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜品名称
     */
    private String name;

    /**
     * 菜品分类
     */
    private String category;

    /**
     * 菜品简介
     */
    private String description;

    /**
     * 菜品封面地址
     */
    private String coverUrl;

    /**
     * 排序值
     */
    private Integer sort;

    /**
     * 状态：0下架，1上架
     */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
