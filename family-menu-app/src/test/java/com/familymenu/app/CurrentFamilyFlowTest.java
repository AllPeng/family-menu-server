package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.familymenu.business.family.dto.UserFamily;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 多家庭归属与当前家庭切换业务流程测试（事务回滚，不污染数据库）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class CurrentFamilyFlowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private FamilyService familyService;

    @Test
    void currentFamilyShouldFollowCreateJoinSwitchAndFallback() {
        String suffix = uniqueSuffix();
        User me = userService.createUser("cf_me_" + suffix, "secret123", "我", null);
        User parent = userService.createUser("cf_parent_" + suffix, "secret123", "爸妈", null);
        User outsider = userService.createUser("cf_outsider_" + suffix, "secret123", "陌生人", null);

        // 创建家庭后自动成为当前家庭
        Family ownFamily = familyService.createFamily("自己家_" + suffix, me.getId());
        assertThat(familyService.resolveCurrentFamilyId(me.getId())).isEqualTo(ownFamily.getId());
        List<UserFamily> families = familyService.listUserFamilies(me.getId());
        assertThat(families).hasSize(1);
        assertThat(families.get(0).isCurrent()).isTrue();
        assertThat(families.get(0).getMembership().getRole()).isEqualTo(FamilyMember.ROLE_OWNER);

        // 爸妈创建家庭，我通过邀请码加入后自动切换到爸妈家，自己家仍然保留
        Family parentsFamily = familyService.createFamily("爸妈家_" + suffix, parent.getId());
        assertThat(familyService.resolveCurrentFamilyId(parent.getId())).isEqualTo(parentsFamily.getId());
        FamilyMember joined = familyService.joinByInviteCode(me.getId(), parentsFamily.getInviteCode());
        assertThat(joined.getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);
        assertThat(familyService.resolveCurrentFamilyId(me.getId())).isEqualTo(parentsFamily.getId());

        families = familyService.listUserFamilies(me.getId());
        assertThat(families).hasSize(2);
        assertThat(families).filteredOn(UserFamily::isCurrent)
                .extracting(userFamily -> userFamily.getFamily().getId())
                .containsExactly(parentsFamily.getId());
        UserFamily parentsMembership = families.stream()
                .filter(userFamily -> userFamily.getFamily().getId().equals(parentsFamily.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(parentsMembership.getMembership().getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);

        // 切换回自己家
        UserFamily switched = familyService.switchCurrentFamily(me.getId(), ownFamily.getId());
        assertThat(switched.isCurrent()).isTrue();
        assertThat(switched.getMembership().getRole()).isEqualTo(FamilyMember.ROLE_OWNER);
        assertThat(familyService.resolveCurrentFamilyId(me.getId())).isEqualTo(ownFamily.getId());
        assertThat(familyService.listUserFamilies(me.getId())).filteredOn(UserFamily::isCurrent)
                .extracting(userFamily -> userFamily.getFamily().getId())
                .containsExactly(ownFamily.getId());

        // 非成员不能切换，不存在的家庭返回 FAMILY_NOT_FOUND
        Family outsiderFamily = familyService.createFamily("陌生家庭_" + suffix, outsider.getId());
        assertThatThrownBy(() -> familyService.switchCurrentFamily(me.getId(), outsiderFamily.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThatThrownBy(() -> familyService.switchCurrentFamily(me.getId(), -1L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_NOT_FOUND.getCode());

        // 被直接添加成员的用户未设置当前家庭时，回退到第一个有效家庭
        User invited = userService.createUser("cf_invited_" + suffix, "secret123", "被邀请人", null);
        familyService.addMember(parentsFamily.getId(), invited.getId());
        List<UserFamily> invitedFamilies = familyService.listUserFamilies(invited.getId());
        assertThat(invitedFamilies).hasSize(1);
        assertThat(invitedFamilies.get(0).isCurrent()).isTrue();
        assertThat(familyService.resolveCurrentFamilyId(invited.getId())).isEqualTo(parentsFamily.getId());

        // 当前家庭对应的爸妈家解散后，回退到自己家
        familyService.switchCurrentFamily(me.getId(), parentsFamily.getId());
        assertThat(familyService.resolveCurrentFamilyId(me.getId())).isEqualTo(parentsFamily.getId());
        familyService.dissolveFamily(parentsFamily.getId(), parent.getId());
        assertThat(familyService.resolveCurrentFamilyId(me.getId())).isEqualTo(ownFamily.getId());
        families = familyService.listUserFamilies(me.getId());
        assertThat(families).hasSize(1);
        assertThat(families.get(0).isCurrent()).isTrue();
        assertThat(families.get(0).getFamily().getId()).isEqualTo(ownFamily.getId());

        // 没有家庭的用户当前家庭为空
        assertThat(familyService.resolveCurrentFamilyId(outsider.getId())).isEqualTo(outsiderFamily.getId());
        User noFamily = userService.createUser("cf_none_" + suffix, "secret123", "无家庭", null);
        assertThat(familyService.resolveCurrentFamilyId(noFamily.getId())).isNull();
    }

    @Test
    void sameUserShouldNotHaveDuplicateFamilyNames() {
        String suffix = uniqueSuffix();
        User owner = userService.createUser("cf_dup_owner_" + suffix, "secret123", "重名测试", null);
        User other = userService.createUser("cf_dup_other_" + suffix, "secret123", "其他用户", null);

        Family first = familyService.createFamily("重名家庭_" + suffix, owner.getId());

        // 同一用户只能创建一个家庭，再次创建直接受限
        assertThatThrownBy(() -> familyService.createFamily("  重名家庭_" + suffix + "  ", owner.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_CREATE_LIMIT.getCode());

        // 不同用户可以各自拥有同名家庭
        Family sameNameOther = familyService.createFamily("重名家庭_" + suffix, other.getId());
        assertThat(sameNameOther.getFamilyName()).isEqualTo("重名家庭_" + suffix);

        // 已拥有同名家庭的用户不能通过邀请码再加入另一个同名家庭
        assertThatThrownBy(() -> familyService.joinByInviteCode(other.getId(), first.getInviteCode()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_NAME_DUPLICATE.getCode());

        // 修改家庭名称不能与成员已有家庭重名：other 改名后加入 owner 的家庭，双方各自拥有一个家庭
        familyService.renameFamily(sameNameOther.getId(), "另起炉灶_" + suffix, other.getId());
        familyService.joinByInviteCode(other.getId(), first.getInviteCode());
        assertThatThrownBy(() -> familyService.renameFamily(first.getId(), "另起炉灶_" + suffix, owner.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_NAME_DUPLICATE.getCode());
        Family renamed = familyService.renameFamily(first.getId(), "新名字_" + suffix, owner.getId());
        assertThat(renamed.getFamilyName()).isEqualTo("新名字_" + suffix);
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }
}
