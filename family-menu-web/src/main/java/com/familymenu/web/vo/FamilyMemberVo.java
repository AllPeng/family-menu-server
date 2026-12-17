package com.familymenu.web.vo;

import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.user.entity.User;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 家庭成员视图对象。
 */
@Getter
public class FamilyMemberVo {

    private final Long id;

    private final Long userId;

    private final String username;

    private final String nickname;

    private final String avatar;

    private final String role;

    /**
     * 成员状态：1正常，0已退出
     */
    private final Integer status;

    private final LocalDateTime joinedAt;

    private FamilyMemberVo(Long id, Long userId, String username, String nickname, String avatar,
                           String role, Integer status, LocalDateTime joinedAt) {
        this.id = id;
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.avatar = avatar;
        this.role = role;
        this.status = status;
        this.joinedAt = joinedAt;
    }

    public static FamilyMemberVo from(FamilyMember member, User user) {
        return new FamilyMemberVo(
                member.getId(),
                member.getUserId(),
                user == null ? null : user.getUsername(),
                user == null ? null : user.getNickname(),
                user == null ? null : user.getAvatar(),
                member.getRole(),
                member.getStatus(),
                member.getJoinedAt());
    }
}
