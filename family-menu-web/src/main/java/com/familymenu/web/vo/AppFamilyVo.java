package com.familymenu.web.vo;

import com.familymenu.business.family.entity.Family;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 小程序端家庭视图对象：家庭基础信息 + 当前用户在该家庭中的角色。
 */
@Getter
public class AppFamilyVo {

    private final Long id;

    private final String familyName;

    private final Long ownerId;

    private final String ownerNickname;

    private final String inviteCode;

    private final long memberCount;

    /**
     * 当前用户在该家庭中的角色：OWNER / MEMBER
     */
    private final String myRole;

    /**
     * 是否为当前用户的小程序当前家庭
     */
    private final boolean current;

    private final LocalDateTime createdAt;

    private AppFamilyVo(Long id, String familyName, Long ownerId, String ownerNickname, String inviteCode,
                        long memberCount, String myRole, boolean current, LocalDateTime createdAt) {
        this.id = id;
        this.familyName = familyName;
        this.ownerId = ownerId;
        this.ownerNickname = ownerNickname;
        this.inviteCode = inviteCode;
        this.memberCount = memberCount;
        this.myRole = myRole;
        this.current = current;
        this.createdAt = createdAt;
    }

    public static AppFamilyVo from(Family family, String ownerNickname, long memberCount, String myRole,
                                   boolean current) {
        return new AppFamilyVo(
                family.getId(),
                family.getFamilyName(),
                family.getOwnerId(),
                ownerNickname,
                family.getInviteCode(),
                memberCount,
                myRole,
                current,
                family.getCreatedAt());
    }
}
