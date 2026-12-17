package com.familymenu.business.task.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 家庭任务实体，对应表 biz_family_task（物理删除）。
 */
@Getter
@Setter
@TableName("biz_family_task")
public class FamilyTask {

    /**
     * 任务类型：做菜
     */
    public static final String TYPE_COOKING = "COOKING";

    /**
     * 任务类型：采购
     */
    public static final String TYPE_SHOPPING = "SHOPPING";

    /**
     * 状态：待领取
     */
    public static final int STATUS_PENDING = 0;

    /**
     * 状态：已领取
     */
    public static final int STATUS_ACCEPTED = 1;

    /**
     * 状态：已完成
     */
    public static final int STATUS_COMPLETED = 2;

    /**
     * 状态：已取消
     */
    public static final int STATUS_CANCELLED = 3;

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
     * 采购清单ID（预留，可为空）
     */
    private Long shoppingListId;

    /**
     * 关联菜谱ID（做菜任务可为空）
     */
    private Long recipeId;

    /**
     * 任务类型：COOKING/SHOPPING
     */
    private String taskType;

    /**
     * 任务名称
     */
    private String title;

    /**
     * 领取人用户ID（待领取时为空）
     */
    private Long assigneeId;

    /**
     * 状态：0待领取，1已领取，2已完成，3已取消
     */
    private Integer status;

    /**
     * 领取时间
     */
    private LocalDateTime acceptedAt;

    /**
     * 开始时间（预留）
     */
    private LocalDateTime startedAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 取消时间
     */
    private LocalDateTime cancelledAt;

    /**
     * 发布人用户ID
     */
    private Long creatorId;

    /**
     * 备注
     */
    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
