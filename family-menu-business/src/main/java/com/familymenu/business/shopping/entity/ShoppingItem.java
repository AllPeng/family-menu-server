package com.familymenu.business.shopping.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 采购明细实体，对应表 biz_shopping_item（物理删除）。
 */
@Getter
@Setter
@TableName("biz_shopping_item")
public class ShoppingItem {

    /**
     * 是否已购买：否
     */
    public static final int PURCHASED_NO = 0;

    /**
     * 是否已购买：是
     */
    public static final int PURCHASED_YES = 1;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 采购清单ID
     */
    private Long shoppingListId;

    /**
     * 食材显示名称
     */
    private String ingredientName;

    /**
     * 标准食材名称
     */
    private String ingredientKey;

    /**
     * 采购数量
     */
    private BigDecimal amount;

    /**
     * 单位
     */
    private String unit;

    /**
     * 是否已购买：0否，1是
     */
    private Integer isPurchased;

    /**
     * 购买人ID
     */
    private Long purchasedBy;

    /**
     * 购买时间
     */
    private LocalDateTime purchasedAt;

    /**
     * 备注
     */
    private String remark;

    /**
     * 排序值
     */
    private Integer sort;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
