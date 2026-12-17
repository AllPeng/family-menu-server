package com.familymenu.business.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.mapper.FamilyMapper;
import com.familymenu.business.family.mapper.FamilyMemberMapper;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.mapper.UserMapper;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 用户服务实现。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 单页最大查询条数
     */
    private static final long MAX_PAGE_SIZE = 100L;

    /**
     * 微信用户默认昵称
     */
    private static final String DEFAULT_WECHAT_NICKNAME = "微信用户";

    @Override
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User createUser(String username, String password, String nickname, String phone) {
        return doCreate(username, password, nickname, phone, User.ROLE_USER);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User createAdmin(String username, String password, String nickname, String phone) {
        return doCreate(username, password, nickname, phone, User.ROLE_ADMIN);
    }

    private User doCreate(String username, String password, String nickname, String phone, String role) {
        Long sameUsernameCount = userMapper.selectCount(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (sameUsernameCount > 0) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
        }

        String normalizedPhone = (phone == null || phone.isBlank()) ? null : phone;
        if (normalizedPhone != null) {
            Long samePhoneCount = userMapper.selectCount(
                    Wrappers.<User>lambdaQuery().eq(User::getPhone, normalizedPhone));
            if (samePhoneCount > 0) {
                throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS, "手机号已被注册");
            }
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setPhone(normalizedPhone);
        user.setRole(role);
        user.setStatus(User.STATUS_ENABLED);
        userMapper.insert(user);
        return user;
    }

    @Override
    public User login(String username, String password) {
        return authenticate(username, password, false);
    }

    @Override
    public User loginAdmin(String username, String password) {
        return authenticate(username, password, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateProfile(Long userId, String nickname, String avatar, String phone) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        String normalizedNickname = normalizeBlank(nickname);
        if (normalizedNickname == null) {
            throw new BusinessException(ErrorCode.PARAM_VALIDATION_ERROR, "昵称不能为空");
        }
        String normalizedPhone = normalizeBlank(phone);
        if (normalizedPhone != null) {
            Long samePhoneCount = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                    .eq(User::getPhone, normalizedPhone)
                    .ne(User::getId, userId));
            if (samePhoneCount > 0) {
                throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS, "手机号已被其他账号绑定");
            }
        }

        LambdaUpdateWrapper<User> update = Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getNickname, normalizedNickname);
        String normalizedAvatar = normalizeBlank(avatar);
        if (normalizedAvatar != null) {
            update.set(User::getAvatar, normalizedAvatar);
        }
        if (phone != null) {
            // 手机号传空字符串表示解除绑定，需显式 set null，updateById 会忽略 null 字段
            update.set(User::getPhone, normalizedPhone);
        }
        userMapper.update(null, update);
        return userMapper.selectById(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId, Long operatorId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (Objects.equals(userId, operatorId)) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_SELF);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        cleanupFamilyRelations(userId);
        // 逻辑删除前释放唯一字段，避免同一账号/手机号/微信后续无法重新注册
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getUsername, null)
                .set(User::getPhone, null)
                .set(User::getOpenid, null)
                .set(User::getUnionid, null)
                .set(User::getCurrentFamilyId, null));
        userMapper.deleteById(userId);
    }

    /**
     * 清理被删除用户的家庭关系：其创建的家庭有剩余成员则转让创建者，无成员则解散；
     * 其加入的其他家庭将成员关系置为已退出。
     */
    private void cleanupFamilyRelations(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Family> ownedFamilies = familyMapper.selectList(Wrappers.<Family>lambdaQuery()
                .eq(Family::getOwnerId, userId)
                .eq(Family::getStatus, Family.STATUS_NORMAL));
        for (Family family : ownedFamilies) {
            List<FamilyMember> remainingMembers = familyMemberMapper.selectList(Wrappers.<FamilyMember>lambdaQuery()
                    .eq(FamilyMember::getFamilyId, family.getId())
                    .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                    .ne(FamilyMember::getUserId, userId)
                    .orderByAsc(FamilyMember::getJoinedAt)
                    .orderByAsc(FamilyMember::getId));
            if (remainingMembers.isEmpty()) {
                // 没有其他成员，解散家庭（与创建者主动解散保持一致）
                Family familyUpdate = new Family();
                familyUpdate.setId(family.getId());
                familyUpdate.setStatus(Family.STATUS_DISSOLVED);
                familyMapper.updateById(familyUpdate);
                familyMapper.deleteById(family.getId());
                familyMemberMapper.update(null, Wrappers.<FamilyMember>lambdaUpdate()
                        .eq(FamilyMember::getFamilyId, family.getId())
                        .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                        .set(FamilyMember::getStatus, FamilyMember.STATUS_LEFT)
                        .set(FamilyMember::getLeftAt, now));
            } else {
                // 转让创建者：优先转给尚未拥有家庭的最早成员，避免违反“一人只能创建一个家庭”的限制；
                // 若所有剩余成员都已有家庭，则仍转给最早加入的成员以保证家庭有人管理
                FamilyMember newOwner = pickNewOwner(remainingMembers);
                FamilyMember memberUpdate = new FamilyMember();
                memberUpdate.setId(newOwner.getId());
                memberUpdate.setRole(FamilyMember.ROLE_OWNER);
                familyMemberMapper.updateById(memberUpdate);
                Family familyUpdate = new Family();
                familyUpdate.setId(family.getId());
                familyUpdate.setOwnerId(newOwner.getUserId());
                familyMapper.updateById(familyUpdate);
            }
        }
        // 将用户在所有家庭中的活跃成员关系置为已退出（含已转让/解散的家庭）
        familyMemberMapper.update(null, Wrappers.<FamilyMember>lambdaUpdate()
                .eq(FamilyMember::getUserId, userId)
                .eq(FamilyMember::getStatus, FamilyMember.STATUS_ACTIVE)
                .set(FamilyMember::getStatus, FamilyMember.STATUS_LEFT)
                .set(FamilyMember::getLeftAt, now));
    }

    /**
     * 从剩余成员中挑选新创建者：优先最早加入且尚未拥有正常家庭（未被删除）的成员。
     */
    private FamilyMember pickNewOwner(List<FamilyMember> remainingMembers) {
        for (FamilyMember member : remainingMembers) {
            Long ownedCount = familyMapper.selectCount(Wrappers.<Family>lambdaQuery()
                    .eq(Family::getOwnerId, member.getUserId())
                    .eq(Family::getStatus, Family.STATUS_NORMAL));
            if (ownedCount == 0) {
                return member;
            }
        }
        return remainingMembers.get(0);
    }

    private User authenticate(String username, String password, boolean requireAdmin) {
        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (user == null || !StringUtils.hasText(user.getPassword())
                || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!Integer.valueOf(User.STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        if (requireAdmin && !User.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(ErrorCode.ADMIN_ONLY);
        }

        LocalDateTime now = LocalDateTime.now();
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(now);
        userMapper.updateById(update);
        user.setLastLoginAt(now);
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User loginByWechat(String openid, String unionid, String nickname, String avatar) {
        String normalizedOpenid = normalizeBlank(openid);
        if (normalizedOpenid == null) {
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, "微信身份标识缺失");
        }
        String normalizedUnionid = normalizeBlank(unionid);
        User user = findByOpenid(normalizedOpenid);
        if (user == null && normalizedUnionid != null) {
            user = findByUnionid(normalizedUnionid);
            if (user != null && !StringUtils.hasText(user.getOpenid())) {
                // 同一开放平台用户首次在小程序登录时补充绑定 openid
                User bind = new User();
                bind.setId(user.getId());
                bind.setOpenid(normalizedOpenid);
                userMapper.updateById(bind);
                user.setOpenid(normalizedOpenid);
            }
        }
        if (user == null) {
            return createWechatUser(normalizedOpenid, normalizedUnionid, nickname, avatar);
        }
        if (!Integer.valueOf(User.STATUS_ENABLED).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        return updateWechatLogin(user, normalizedUnionid, nickname, avatar);
    }

    private User findByOpenid(String openid) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getOpenid, openid));
    }

    private User findByUnionid(String unionid) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUnionid, unionid));
    }

    private User createWechatUser(String openid, String unionid, String nickname, String avatar) {
        LocalDateTime now = LocalDateTime.now();
        String normalizedNickname = normalizeBlank(nickname);
        User user = new User();
        user.setOpenid(openid);
        user.setUnionid(unionid);
        user.setNickname(normalizedNickname == null ? DEFAULT_WECHAT_NICKNAME : normalizedNickname);
        user.setAvatar(normalizeBlank(avatar));
        user.setRole(User.ROLE_USER);
        user.setStatus(User.STATUS_ENABLED);
        user.setLastLoginAt(now);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            // 并发首次登录时另一请求已创建，回查复用该用户
            User existing = findByOpenid(openid);
            if (existing == null) {
                throw ex;
            }
            if (!Integer.valueOf(User.STATUS_ENABLED).equals(existing.getStatus())) {
                throw new BusinessException(ErrorCode.USER_DISABLED);
            }
            return updateWechatLogin(existing, unionid, nickname, avatar);
        }
        return user;
    }

    private User updateWechatLogin(User user, String unionid, String nickname, String avatar) {
        LocalDateTime now = LocalDateTime.now();
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(now);
        if (unionid != null && !StringUtils.hasText(user.getUnionid())) {
            update.setUnionid(unionid);
            user.setUnionid(unionid);
        }
        String normalizedNickname = normalizeBlank(nickname);
        if (normalizedNickname != null) {
            update.setNickname(normalizedNickname);
            user.setNickname(normalizedNickname);
        }
        String normalizedAvatar = normalizeBlank(avatar);
        if (normalizedAvatar != null) {
            update.setAvatar(normalizedAvatar);
            user.setAvatar(normalizedAvatar);
        }
        userMapper.updateById(update);
        user.setLastLoginAt(now);
        return user;
    }

    private String normalizeBlank(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    @Override
    public IPage<User> pageUsers(String keyword, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<User> query = Wrappers.<User>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(User::getUsername, keyword)
                        .or()
                        .like(User::getNickname, keyword)
                        .or()
                        .like(User::getPhone, keyword))
                .orderByDesc(User::getCreatedAt);
        return userMapper.selectPage(new Page<>(current, pageSize), query);
    }

    @Override
    public Map<Long, User> mapByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (first, second) -> first));
    }

    @Override
    public void updateCurrentFamilyId(Long userId, Long familyId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getCurrentFamilyId, familyId));
    }
}
