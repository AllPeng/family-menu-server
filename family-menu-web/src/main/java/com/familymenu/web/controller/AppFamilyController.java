package com.familymenu.web.controller;

import com.familymenu.business.family.dto.UserFamily;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.FamilyCreateRequest;
import com.familymenu.web.dto.FamilyCurrentRequest;
import com.familymenu.web.dto.FamilyJoinRequest;
import com.familymenu.web.vo.AppFamilyVo;
import com.familymenu.web.vo.FamilyMemberVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端家庭接口，仅要求登录用户访问，并校验家庭归属。
 */
@Tag(name = "小程序家庭接口")
@RestController
@RequestMapping("/app/families")
public class AppFamilyController {

    private final FamilyService familyService;
    private final UserService userService;

    public AppFamilyController(FamilyService familyService, UserService userService) {
        this.familyService = familyService;
        this.userService = userService;
    }

    @Operation(summary = "我的家庭列表")
    @GetMapping("/mine")
    public Result<List<AppFamilyVo>> listMine() {
        List<UserFamily> userFamilies = familyService.listUserFamilies(UserContext.getUserId());
        List<Long> familyIds = userFamilies.stream().map(userFamily -> userFamily.getFamily().getId()).toList();
        Set<Long> ownerIds = userFamilies.stream()
                .map(userFamily -> userFamily.getFamily().getOwnerId())
                .collect(Collectors.toSet());
        Map<Long, User> ownerMap = userService.mapByIds(ownerIds);
        Map<Long, Long> memberCounts = familyService.countActiveMembers(familyIds);
        List<AppFamilyVo> records = userFamilies.stream()
                .map(userFamily -> toVo(
                        userFamily.getFamily(),
                        userFamily.getMembership().getRole(),
                        ownerMap,
                        memberCounts,
                        userFamily.isCurrent()))
                .toList();
        return Result.success(records);
    }

    @Operation(summary = "创建家庭，创建者自动成为 OWNER")
    @PostMapping
    public Result<AppFamilyVo> createFamily(@Valid @RequestBody FamilyCreateRequest request) {
        Family family = familyService.createFamily(request.getFamilyName(), UserContext.getUserId());
        return Result.success(buildSingleVo(family, FamilyMember.ROLE_OWNER, true));
    }

    @Operation(summary = "通过邀请码加入家庭")
    @PostMapping("/join")
    public Result<AppFamilyVo> joinFamily(@Valid @RequestBody FamilyJoinRequest request) {
        FamilyMember member = familyService.joinByInviteCode(UserContext.getUserId(), request.getInviteCode());
        Family family = familyService.getFamily(member.getFamilyId());
        return Result.success(buildSingleVo(family, member.getRole(), true));
    }

    @Operation(summary = "切换当前家庭（仅家庭成员）")
    @PutMapping("/current")
    public Result<AppFamilyVo> switchCurrentFamily(@Valid @RequestBody FamilyCurrentRequest request) {
        UserFamily userFamily = familyService.switchCurrentFamily(UserContext.getUserId(), request.getFamilyId());
        return Result.success(buildSingleVo(
                userFamily.getFamily(), userFamily.getMembership().getRole(), true));
    }

    @Operation(summary = "家庭详情（仅家庭成员）")
    @GetMapping("/{id}")
    public Result<AppFamilyVo> getFamily(@PathVariable("id") Long id) {
        FamilyMember member = familyService.requireActiveMember(id, UserContext.getUserId());
        Family family = familyService.getFamily(id);
        boolean current = id.equals(familyService.resolveCurrentFamilyId(UserContext.getUserId()));
        return Result.success(buildSingleVo(family, member.getRole(), current));
    }

    @Operation(summary = "家庭成员列表（仅家庭成员）")
    @GetMapping("/{id}/members")
    public Result<List<FamilyMemberVo>> listMembers(@PathVariable("id") Long id) {
        familyService.requireActiveMember(id, UserContext.getUserId());
        List<FamilyMember> members = familyService.listMembers(id);
        Set<Long> userIds = members.stream().map(FamilyMember::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userService.mapByIds(userIds);
        List<FamilyMemberVo> records = members.stream()
                .map(member -> FamilyMemberVo.from(member, userMap.get(member.getUserId())))
                .toList();
        return Result.success(records);
    }

    private AppFamilyVo buildSingleVo(Family family, String myRole, boolean current) {
        Map<Long, User> ownerMap = userService.mapByIds(List.of(family.getOwnerId()));
        Map<Long, Long> memberCounts = familyService.countActiveMembers(List.of(family.getId()));
        return toVo(family, myRole, ownerMap, memberCounts, current);
    }

    private AppFamilyVo toVo(Family family, String myRole, Map<Long, User> ownerMap,
                             Map<Long, Long> memberCounts, boolean current) {
        User owner = ownerMap.get(family.getOwnerId());
        return AppFamilyVo.from(
                family,
                owner == null ? null : owner.getNickname(),
                memberCounts.getOrDefault(family.getId(), 0L),
                myRole,
                current);
    }
}
