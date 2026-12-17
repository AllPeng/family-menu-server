package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.FamilyCreateRequest;
import com.familymenu.web.dto.FamilyMemberAddRequest;
import com.familymenu.web.dto.FamilyUpdateRequest;
import com.familymenu.web.vo.FamilyMemberVo;
import com.familymenu.web.vo.FamilyVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 家庭管理接口。
 */
@Tag(name = "家庭管理接口")
@RestController
@RequestMapping("/families")
public class FamilyController {

    private final FamilyService familyService;
    private final UserService userService;

    public FamilyController(FamilyService familyService, UserService userService) {
        this.familyService = familyService;
        this.userService = userService;
    }

    @Operation(summary = "分页查询家庭")
    @GetMapping
    public Result<PageResult<FamilyVo>> pageFamilies(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        IPage<Family> familyPage = familyService.pageFamilies(keyword, page, size);
        List<Family> families = familyPage.getRecords();
        List<Long> familyIds = families.stream().map(Family::getId).toList();
        Set<Long> ownerIds = families.stream().map(Family::getOwnerId).collect(Collectors.toSet());
        Map<Long, User> ownerMap = userService.mapByIds(ownerIds);
        Map<Long, Long> memberCounts = familyService.countActiveMembers(familyIds);
        List<FamilyVo> records = families.stream()
                .map(family -> toVo(family, ownerMap, memberCounts))
                .toList();
        return Result.success(PageResult.of(
                records,
                familyPage.getTotal(),
                familyPage.getCurrent(),
                familyPage.getSize()));
    }

    @Operation(summary = "创建家庭（创建者为当前登录用户）")
    @PostMapping
    public Result<FamilyVo> createFamily(@Valid @RequestBody FamilyCreateRequest request) {
        Family family = familyService.createFamily(request.getFamilyName(), UserContext.getUserId());
        return Result.success(buildSingleVo(family));
    }

    @Operation(summary = "修改家庭名称（仅创建者）")
    @PutMapping("/{id}")
    public Result<FamilyVo> renameFamily(
            @PathVariable("id") Long id,
            @Valid @RequestBody FamilyUpdateRequest request) {
        Family family = familyService.renameFamily(id, request.getFamilyName(), UserContext.getUserId());
        return Result.success(buildSingleVo(family));
    }

    @Operation(summary = "解散家庭（仅创建者）")
    @DeleteMapping("/{id}")
    public Result<Void> dissolveFamily(@PathVariable("id") Long id) {
        familyService.dissolveFamily(id, UserContext.getUserId());
        return Result.success();
    }

    @Operation(summary = "查询家庭有效成员")
    @GetMapping("/{id}/members")
    public Result<List<FamilyMemberVo>> listMembers(@PathVariable("id") Long id) {
        List<FamilyMember> members = familyService.listMembers(id);
        Set<Long> userIds = members.stream().map(FamilyMember::getUserId).collect(Collectors.toSet());
        Map<Long, User> userMap = userService.mapByIds(userIds);
        List<FamilyMemberVo> records = members.stream()
                .map(member -> FamilyMemberVo.from(member, userMap.get(member.getUserId())))
                .toList();
        return Result.success(records);
    }

    @Operation(summary = "添加家庭成员")
    @PostMapping("/{id}/members")
    public Result<FamilyMemberVo> addMember(
            @PathVariable("id") Long id,
            @Valid @RequestBody FamilyMemberAddRequest request) {
        FamilyMember member = familyService.addMember(id, request.getUserId());
        User user = userService.getById(member.getUserId());
        return Result.success(FamilyMemberVo.from(member, user));
    }

    private FamilyVo buildSingleVo(Family family) {
        Map<Long, User> ownerMap = userService.mapByIds(List.of(family.getOwnerId()));
        Map<Long, Long> memberCounts = familyService.countActiveMembers(List.of(family.getId()));
        return toVo(family, ownerMap, memberCounts);
    }

    private FamilyVo toVo(Family family, Map<Long, User> ownerMap, Map<Long, Long> memberCounts) {
        User owner = ownerMap.get(family.getOwnerId());
        return FamilyVo.from(
                family,
                owner == null ? null : owner.getNickname(),
                memberCounts.getOrDefault(family.getId(), 0L));
    }
}
