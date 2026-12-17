package com.familymenu.business.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.family.dto.UserFamily;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 家庭服务。
 */
public interface FamilyService {

    /**
     * 分页查询家庭，支持按家庭名称/邀请码模糊搜索。
     *
     * @param keyword 搜索关键词，可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 家庭分页结果
     */
    IPage<Family> pageFamilies(String keyword, long page, long size);

    /**
     * 创建家庭，创建者自动成为 OWNER 成员，并将该家庭设为创建者的当前家庭。
     * 每个用户只能拥有一个正常状态的家庭，但可以加入其他人创建的家庭。
     *
     * @param familyName 家庭名称
     * @param ownerId    创建者用户ID
     * @return 创建成功的家庭
     */
    Family createFamily(String familyName, Long ownerId);

    /**
     * 修改家庭名称（仅创建者可操作）。
     *
     * @param familyId   家庭ID
     * @param familyName 新家庭名称
     * @param operatorId 操作人用户ID
     * @return 修改后的家庭
     */
    Family renameFamily(Long familyId, String familyName, Long operatorId);

    /**
     * 解散家庭（仅创建者可操作）：逻辑删除家庭并置所有成员为已退出。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID
     */
    void dissolveFamily(Long familyId, Long operatorId);

    /**
     * 查询家庭当前有效成员。
     *
     * @param familyId 家庭ID
     * @return 成员列表
     */
    List<FamilyMember> listMembers(Long familyId);

    /**
     * 将用户添加为家庭普通成员。
     *
     * @param familyId 家庭ID
     * @param userId   待添加的用户ID
     * @return 新创建的家庭成员关系
     */
    FamilyMember addMember(Long familyId, Long userId);

    /**
     * 查询用户当前有效加入的家庭及成员角色，仅包含仍正常存在的家庭，按加入时间倒序。
     * 返回结果中会标记当前家庭（用户设置的当前家庭失效时回退到第一个有效家庭）。
     *
     * @param userId 用户ID
     * @return 用户家庭列表
     */
    List<UserFamily> listUserFamilies(Long userId);

    /**
     * 获取家庭详情，不存在或已解散时抛出 FAMILY_NOT_FOUND。
     *
     * @param familyId 家庭ID
     * @return 家庭
     */
    Family getFamily(Long familyId);

    /**
     * 校验用户为家庭当前有效成员并返回成员关系。
     *
     * @param familyId 家庭ID
     * @param userId   用户ID
     * @return 成员关系
     */
    FamilyMember requireActiveMember(Long familyId, Long userId);

    /**
     * 通过邀请码加入家庭，当前用户成为普通成员，并将该家庭设为当前家庭。
     *
     * @param userId     用户ID
     * @param inviteCode 邀请码（忽略首尾空格与大小写）
     * @return 新创建的家庭成员关系
     */
    FamilyMember joinByInviteCode(Long userId, String inviteCode);

    /**
     * 切换用户当前家庭（仅该家庭有效成员可切换）。
     *
     * @param userId   用户ID
     * @param familyId 要切换到的家庭ID
     * @return 切换后的家庭与成员关系（current 为 true）
     */
    UserFamily switchCurrentFamily(Long userId, Long familyId);

    /**
     * 解析用户当前家庭ID：优先用户设置的当前家庭，失效时回退到第一个有效家庭，无家庭返回 null。
     *
     * @param userId 用户ID
     * @return 当前家庭ID，可为空
     */
    Long resolveCurrentFamilyId(Long userId);

    /**
     * 统计多个家庭当前有效成员数量。
     *
     * @param familyIds 家庭ID集合
     * @return 家庭ID -> 成员数量
     */
    Map<Long, Long> countActiveMembers(Collection<Long> familyIds);
}
