package com.familymenu.web.vo;

import com.familymenu.business.family.entity.Family;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 家庭视图对象。
 */
@Getter
public class FamilyVo {

    private final Long id;

    private final String familyName;

    private final Long ownerId;

    private final String ownerNickname;

    private final String inviteCode;

    /**
     * 状态：1正常，0解散
     */
    private final Integer status;

    private final long memberCount;

    private final LocalDateTime createdAt;

    private FamilyVo(Long id, String familyName, Long ownerId, String ownerNickname, String inviteCode,
                     Integer status, long memberCount, LocalDateTime createdAt) {
        this.id = id;
        this.familyName = familyName;
        this.ownerId = ownerId;
        this.ownerNickname = ownerNickname;
        this.inviteCode = inviteCode;
        this.status = status;
        this.memberCount = memberCount;
        this.createdAt = createdAt;
    }

    public static FamilyVo from(Family family, String ownerNickname, long memberCount) {
        return new FamilyVo(
                family.getId(),
                family.getFamilyName(),
                family.getOwnerId(),
                ownerNickname,
                family.getInviteCode(),
                family.getStatus(),
                memberCount,
                family.getCreatedAt());
    }
}
