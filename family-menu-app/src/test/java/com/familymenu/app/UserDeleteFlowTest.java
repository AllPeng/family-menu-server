package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.mapper.FamilyMapper;
import com.familymenu.business.family.mapper.FamilyMemberMapper;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.web.security.JwtTokenProvider;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理后台删除用户流程测试：权限校验、唯一字段释放、家庭关系清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserDeleteFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private FamilyService familyService;

    @Autowired
    private FamilyMapper familyMapper;

    @Autowired
    private FamilyMemberMapper familyMemberMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void adminDeleteUserShouldDeleteAndReleaseUniqueFields() throws Exception {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        String username = "del_target_" + suffix;
        String phone = uniquePhone();
        User target = userService.createUser(username, "secret123", "待删除用户", phone);

        mockMvc.perform(delete("/api/v1/users/{id}", target.getId())
                        .header("Authorization", "Bearer " + tokenOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        assertThat(userService.getById(target.getId())).isNull();
        // 列表查询不再返回已删除用户
        mockMvc.perform(get("/api/v1/users")
                        .param("keyword", username)
                        .header("Authorization", "Bearer " + tokenOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        // 同名账号与手机号可以重新注册
        User recreated = userService.createUser(username, "secret123", "重新注册用户", phone);
        assertThat(recreated.getId()).isNotEqualTo(target.getId());
    }

    @Test
    void deletedWechatUserShouldBeAbleToLoginAgain() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        String openid = "wx_deleted_" + suffix;
        User wxUser = userService.loginByWechat(openid, null, "微信用户", null);

        userService.deleteUser(wxUser.getId(), admin.getId());
        assertThat(userService.getById(wxUser.getId())).isNull();

        User reLogin = userService.loginByWechat(openid, null, "回来的用户", null);
        assertThat(reLogin.getId()).isNotEqualTo(wxUser.getId());
        assertThat(reLogin.getNickname()).isEqualTo("回来的用户");
    }

    @Test
    void adminCannotDeleteSelf() throws Exception {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);

        mockMvc.perform(delete("/api/v1/users/{id}", admin.getId())
                        .header("Authorization", "Bearer " + tokenOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1009));

        assertThat(userService.getById(admin.getId())).isNotNull();
    }

    @Test
    void normalUserCannotDeleteUser() throws Exception {
        String suffix = uniqueSuffix();
        User operator = userService.createUser("del_operator_" + suffix, "secret123", "普通用户", null);
        User target = userService.createUser("del_victim_" + suffix, "secret123", "目标用户", null);

        mockMvc.perform(delete("/api/v1/users/{id}", target.getId())
                        .header("Authorization", "Bearer " + tokenOf(operator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1006));

        assertThat(userService.getById(target.getId())).isNotNull();
    }

    @Test
    void deleteMissingUserShouldReturnNotFound() throws Exception {
        User admin = createAdmin(uniqueSuffix());

        mockMvc.perform(delete("/api/v1/users/{id}", 999_999_999L)
                        .header("Authorization", "Bearer " + tokenOf(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1004));
    }

    @Test
    void deletingOwnerWithMembersShouldTransferOwnership() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        User owner = userService.createUser("del_owner_" + suffix, "secret123", "创建者", null);
        User member = userService.createUser("del_member_" + suffix, "secret123", "家庭成员", null);
        Family family = familyService.createFamily("删除测试家庭A" + suffix, owner.getId());
        familyService.addMember(family.getId(), member.getId());

        userService.deleteUser(owner.getId(), admin.getId());

        Family updated = familyMapper.selectById(family.getId());
        assertThat(updated).isNotNull();
        assertThat(updated.getOwnerId()).isEqualTo(member.getId());
        List<FamilyMember> members = familyService.listMembers(family.getId());
        assertThat(members).extracting(FamilyMember::getUserId).containsExactly(member.getId());
        assertThat(members.get(0).getRole()).isEqualTo(FamilyMember.ROLE_OWNER);
    }

    @Test
    void deletingSoleOwnerShouldDissolveFamily() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        User owner = userService.createUser("del_sole_" + suffix, "secret123", "独居创建者", null);
        Family family = familyService.createFamily("删除测试家庭B" + suffix, owner.getId());

        userService.deleteUser(owner.getId(), admin.getId());

        assertThat(familyMapper.selectById(family.getId())).isNull();
        Long activeCount = familyMemberMapper.selectCount(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getFamilyId, family.getId())
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE));
        assertThat(activeCount).isZero();
    }

    @Test
    void deletingNormalMemberShouldLeaveFamily() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        User owner = userService.createUser("del_keep_owner_" + suffix, "secret123", "家庭创建者", null);
        User member = userService.createUser("del_leave_member_" + suffix, "secret123", "退出成员", null);
        Family family = familyService.createFamily("删除测试家庭C" + suffix, owner.getId());
        familyService.addMember(family.getId(), member.getId());

        userService.deleteUser(member.getId(), admin.getId());

        assertThat(familyMapper.selectById(family.getId())).isNotNull();
        assertThat(familyService.listMembers(family.getId()))
                .extracting(FamilyMember::getUserId)
                .containsExactly(owner.getId());
    }

    @Test
    void deletingOwnerShouldPreferMemberWithoutOwnFamily() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        User owner = userService.createUser("del_pref_owner_" + suffix, "secret123", "创建者", null);
        User memberWithFamily = userService.createUser("del_pref_has_" + suffix, "secret123", "已有家庭", null);
        User memberFree = userService.createUser("del_pref_free_" + suffix, "secret123", "无家庭", null);
        Family ownerFamily = familyService.createFamily("转让测试家庭A" + suffix, owner.getId());
        familyService.createFamily("已有家庭A" + suffix, memberWithFamily.getId());
        // 先加入的是已有自己家庭的成员，后加入的成员尚未拥有家庭
        familyService.addMember(ownerFamily.getId(), memberWithFamily.getId());
        familyService.addMember(ownerFamily.getId(), memberFree.getId());

        userService.deleteUser(owner.getId(), admin.getId());

        Family updated = familyMapper.selectById(ownerFamily.getId());
        assertThat(updated).isNotNull();
        assertThat(updated.getOwnerId()).isEqualTo(memberFree.getId());
        List<FamilyMember> members = familyService.listMembers(ownerFamily.getId());
        assertThat(members).extracting(FamilyMember::getUserId)
                .containsExactly(memberWithFamily.getId(), memberFree.getId());
        FamilyMember newOwnerMember = members.stream()
                .filter(member -> member.getUserId().equals(memberFree.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(newOwnerMember.getRole()).isEqualTo(FamilyMember.ROLE_OWNER);
        FamilyMember otherMember = members.stream()
                .filter(member -> member.getUserId().equals(memberWithFamily.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(otherMember.getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);
    }

    @Test
    void deletingOwnerWhenAllMembersOwnFamilyShouldStillTransfer() {
        String suffix = uniqueSuffix();
        User admin = createAdmin(suffix);
        User owner = userService.createUser("del_all_owner_" + suffix, "secret123", "创建者", null);
        User memberWithFamily = userService.createUser("del_all_member_" + suffix, "secret123", "已有家庭", null);
        Family ownerFamily = familyService.createFamily("转让测试家庭B" + suffix, owner.getId());
        familyService.createFamily("已有家庭B" + suffix, memberWithFamily.getId());
        familyService.addMember(ownerFamily.getId(), memberWithFamily.getId());

        userService.deleteUser(owner.getId(), admin.getId());

        Family updated = familyMapper.selectById(ownerFamily.getId());
        assertThat(updated).isNotNull();
        assertThat(updated.getOwnerId()).isEqualTo(memberWithFamily.getId());
        assertThat(familyService.listMembers(ownerFamily.getId()))
                .singleElement()
                .satisfies(member -> {
                    assertThat(member.getUserId()).isEqualTo(memberWithFamily.getId());
                    assertThat(member.getRole()).isEqualTo(FamilyMember.ROLE_OWNER);
                });
    }

    private User createAdmin(String suffix) {
        return userService.createAdmin("del_admin_" + suffix, "secret123", "删除管理员", null);
    }

    private String tokenOf(User user) {
        return jwtTokenProvider.generateToken(user.getId(), user.getUsername());
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }

    private String uniquePhone() {
        long tail = Math.abs(System.nanoTime()) % 100_000_000L;
        return "139" + String.format("%08d", tail);
    }
}
