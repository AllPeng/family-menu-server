package com.familymenu.business.family.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.family.dto.UserFamily;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.mapper.FamilyMapper;
import com.familymenu.business.family.mapper.FamilyMemberMapper;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 家庭服务实现。
 */
@Service
@RequiredArgsConstructor
public class FamilyServiceImpl implements FamilyService {

    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final UserService userService;

    /**
     * 单页最大查询条数
     */
    private static final long MAX_PAGE_SIZE = 100L;

    /**
     * 邀请码字符集（去除易混淆的 0/O/1/I）
     */
    private static final char[] INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private static final int INVITE_CODE_LENGTH = 8;

    private static final int INVITE_CODE_MAX_RETRY = 10;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public IPage<Family> pageFamilies(String keyword, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Family> query = Wrappers.<Family>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Family::getFamilyName, keyword)
                        .or()
                        .like(Family::getInviteCode, keyword))
                .orderByDesc(Family::getCreatedAt);
        return familyMapper.selectPage(new Page<>(current, pageSize), query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Family createFamily(String familyName, Long ownerId) {
        LocalDateTime now = LocalDateTime.now();
        Family family = new Family();
        family.setFamilyName(familyName.trim());
        family.setOwnerId(ownerId);
        family.setInviteCode(generateInviteCode());
        family.setStatus(Family.STATUS_NORMAL);
        familyMapper.insert(family);

        FamilyMember member = new FamilyMember();
        member.setFamilyId(family.getId());
        member.setUserId(ownerId);
        member.setRole(FamilyMember.ROLE_OWNER);
        member.setStatus(FamilyMember.STATUS_ACTIVE);
        member.setJoinedAt(now);
        familyMemberMapper.insert(member);
        return family;
    }

    @Override
    public Family renameFamily(Long familyId, String familyName, Long operatorId) {
        Family family = requireFamily(familyId);
        checkOwnerOrAdmin(family, operatorId);
        family.setFamilyName(familyName.trim());
        familyMapper.updateById(family);
        return family;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dissolveFamily(Long familyId, Long operatorId) {
        Family family = requireFamily(familyId);
        checkOwnerOrAdmin(family, operatorId);

        family.setStatus(Family.STATUS_DISSOLVED);
        familyMapper.updateById(family);
        familyMapper.deleteById(familyId);

        familyMemberMapper.update(null, Wrappers.<FamilyMember>lambdaUpdate()
                .eq(FamilyMember::getFamilyId, familyId)
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                .set(FamilyMember::getStatus, FamilyMember.STATUS_LEFT)
                .set(FamilyMember::getLeftAt, LocalDateTime.now()));
    }

    @Override
    public List<FamilyMember> listMembers(Long familyId) {
        requireFamily(familyId);
        return familyMemberMapper.selectList(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getFamilyId, familyId)
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                .orderByAsc(FamilyMember::getJoinedAt)
                .orderByAsc(FamilyMember::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyMember addMember(Long familyId, Long userId) {
        requireFamily(familyId);
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        Long activeCount = familyMemberMapper.selectCount(
                Wrappers.<FamilyMember>lambdaQuery()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId)
                        .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE));
        if (activeCount > 0) {
            throw new BusinessException(ErrorCode.FAMILY_MEMBER_ALREADY_EXISTS);
        }
        FamilyMember member = new FamilyMember();
        member.setFamilyId(familyId);
        member.setUserId(userId);
        member.setRole(FamilyMember.ROLE_MEMBER);
        member.setStatus(FamilyMember.STATUS_ACTIVE);
        member.setJoinedAt(LocalDateTime.now());
        familyMemberMapper.insert(member);
        return member;
    }

    @Override
    public List<UserFamily> listUserFamilies(Long userId) {
        List<FamilyMember> memberships = familyMemberMapper.selectList(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getUserId, userId)
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                .orderByDesc(FamilyMember::getJoinedAt)
                .orderByDesc(FamilyMember::getId));
        if (memberships.isEmpty()) {
            return List.of();
        }
        List<Long> familyIds = memberships.stream()
                .map(FamilyMember::getFamilyId)
                .distinct()
                .toList();
        Map<Long, Family> familyMap = familyMapper.selectBatchIds(familyIds).stream()
                .filter(family -> Integer.valueOf(Family.STATUS_NORMAL).equals(family.getStatus()))
                .collect(Collectors.toMap(Family::getId, family -> family));
        return memberships.stream()
                .filter(membership -> familyMap.containsKey(membership.getFamilyId()))
                .map(membership -> new UserFamily(familyMap.get(membership.getFamilyId()), membership))
                .toList();
    }

    @Override
    public Family getFamily(Long familyId) {
        return requireFamily(familyId);
    }

    @Override
    public FamilyMember requireActiveMember(Long familyId, Long userId) {
        requireFamily(familyId);
        FamilyMember member = familyMemberMapper.selectOne(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getFamilyId, familyId)
                .eq(FamilyMember::getUserId, userId)
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE));
        if (member == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅家庭成员可访问该家庭");
        }
        return member;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyMember joinByInviteCode(Long userId, String inviteCode) {
        String normalizedCode = inviteCode == null ? "" : inviteCode.trim().toUpperCase(Locale.ROOT);
        Family family = normalizedCode.isEmpty() ? null : familyMapper.selectOne(
                Wrappers.<Family>lambdaQuery()
                        .eq(Family::getInviteCode, normalizedCode)
                        .eq(Family::getStatus, Family.STATUS_NORMAL));
        if (family == null) {
            throw new BusinessException(ErrorCode.FAMILY_INVITE_CODE_INVALID);
        }
        return addMember(family.getId(), userId);
    }

    @Override
    public Map<Long, Long> countActiveMembers(Collection<Long> familyIds) {
        if (familyIds == null || familyIds.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<FamilyMember> query = new QueryWrapper<>();
        query.select("family_id", "COUNT(*) AS member_count")
                .in("family_id", familyIds)
                .eq("status", FamilyMember.STATUS_ACTIVE)
                .groupBy("family_id");
        List<Map<String, Object>> rows = familyMemberMapper.selectMaps(query);
        Map<Long, Long> result = new HashMap<>(rows.size());
        for (Map<String, Object> row : rows) {
            Object familyId = row.get("family_id");
            Object memberCount = row.get("member_count");
            if (familyId instanceof Number id && memberCount instanceof Number count) {
                result.put(id.longValue(), count.longValue());
            }
        }
        return result;
    }

    private Family requireFamily(Long familyId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new BusinessException(ErrorCode.FAMILY_NOT_FOUND);
        }
        return family;
    }

    private void checkOwnerOrAdmin(Family family, Long operatorId) {
        if (Objects.equals(family.getOwnerId(), operatorId)) {
            return;
        }
        User operator = userService.getById(operatorId);
        if (operator != null && User.ROLE_ADMIN.equals(operator.getRole())) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "仅家庭创建者可执行该操作");
    }

    private String generateInviteCode() {
        for (int attempt = 0; attempt < INVITE_CODE_MAX_RETRY; attempt++) {
            StringBuilder code = new StringBuilder(INVITE_CODE_LENGTH);
            for (int i = 0; i < INVITE_CODE_LENGTH; i++) {
                code.append(INVITE_CODE_CHARS[RANDOM.nextInt(INVITE_CODE_CHARS.length)]);
            }
            String inviteCode = code.toString();
            Long exists = familyMapper.selectCount(
                    Wrappers.<Family>lambdaQuery().eq(Family::getInviteCode, inviteCode));
            if (exists == 0) {
                return inviteCode;
            }
        }
        throw new BusinessException(ErrorCode.BUSINESS_ERROR, "生成邀请码失败，请稍后重试");
    }
}
