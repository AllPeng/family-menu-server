package com.familymenu.business.family.dto;

import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import lombok.Getter;

/**
 * 用户与家庭的关联信息：家庭基础信息 + 当前用户的成员关系。
 */
@Getter
public class UserFamily {

    private final Family family;

    private final FamilyMember membership;

    /**
     * 是否为用户的当前家庭
     */
    private final boolean current;

    public UserFamily(Family family, FamilyMember membership, boolean current) {
        this.family = family;
        this.membership = membership;
        this.current = current;
    }
}
