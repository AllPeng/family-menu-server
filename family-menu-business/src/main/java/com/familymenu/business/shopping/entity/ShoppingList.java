package com.familymenu.business.shopping.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 采购清单实体，对应表 biz_shopping_list（按家庭+采购日期唯一）。
 */
@Getter
@Setter
@TableName("biz_shopping_list")
public class ShoppingList {

    /**
     * 状态：待采购
     */
    public static final int STATUS_PENDING = 0;

    /**
     * 状态：采购中
     */
    public static final int STATUS_SHOPPING = 1;

    /**
     * 状态：已完成
     */
    public static final int STATUS_COMPLETED = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 家庭ID
     */
    private Long familyId;

    /**
     * 关联菜单ID（预留，可为空）
     */
    private Long menuId;

    /**
     * 采购日期
     */
    private LocalDate listDate;

    /**
     * 状态：0待采购，1采购中，2已完成
     */
    private Integer status;

    /**
     * 清单生成时间
     */
    private LocalDateTime generatedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
