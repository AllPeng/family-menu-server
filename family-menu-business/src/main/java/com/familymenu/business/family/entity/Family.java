package com.familymenu.business.family.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 家庭实体，对应表 biz_family。
 */
@Getter
@Setter
@TableName("biz_family")
public class Family {

    /**
     * 状态：正常
     */
    public static final int STATUS_NORMAL = 1;

    /**
     * 状态：已解散
     */
    public static final int STATUS_DISSOLVED = 0;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 家庭名称
     */
    private String familyName;

    /**
     * 家庭创建者用户ID
     */
    private Long ownerId;

    /**
     * 家庭邀请码
     */
    private String inviteCode;

    /**
     * 状态：1正常，0解散
     */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
