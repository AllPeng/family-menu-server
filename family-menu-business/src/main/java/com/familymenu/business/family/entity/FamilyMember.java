package com.familymenu.business.family.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 家庭成员实体，对应表 biz_family_member。
 * <p>
 * 表中 active_member_key 为数据库生成列，不映射到实体。
 */
@Getter
@Setter
@TableName("biz_family_member")
public class FamilyMember {

    /**
     * 角色：创建者
     */
    public static final String ROLE_OWNER = "OWNER";

    /**
     * 角色：普通成员
     */
    public static final String ROLE_MEMBER = "MEMBER";

    /**
     * 成员状态：正常
     */
    public static final int STATUS_ACTIVE = 1;

    /**
     * 成员状态：已退出
     */
    public static final int STATUS_LEFT = 0;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 家庭ID
     */
    private Long familyId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 角色：OWNER/ADMIN/MEMBER
     */
    private String role;

    /**
     * 成员状态：1正常，0已退出
     */
    private Integer status;

    private LocalDateTime joinedAt;

    private LocalDateTime leftAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
