package com.familymenu.business.user.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.user.entity.User;
import java.util.Collection;
import java.util.Map;

/**
 * 用户服务。
 */
public interface UserService {

    /**
     * 根据用户 ID 查询用户。
     */
    User getById(Long id);

    /**
     * 创建新用户（普通用户，测试或内部使用；小程序端用户由微信登录自动创建）。
     *
     * @param username 登录账号
     * @param password 明文密码
     * @param nickname 昵称
     * @param phone    手机号，可为空
     * @return 创建成功的用户
     */
    User createUser(String username, String password, String nickname, String phone);

    /**
     * 创建管理员用户（管理后台新增账号使用）。
     *
     * @param username 登录账号
     * @param password 明文密码
     * @param nickname 昵称
     * @param phone    手机号，可为空
     * @return 创建成功的管理员用户
     */
    User createAdmin(String username, String password, String nickname, String phone);

    /**
     * 更新用户个人资料（小程序端“编辑资料”使用）。
     *
     * @param userId   用户ID
     * @param nickname 昵称，必填
     * @param avatar   头像地址，为空时不修改
     * @param phone    手机号；null 不修改，空字符串解绑，非空则校验格式与唯一性后绑定
     * @return 更新后的用户
     */
    User updateProfile(Long userId, String nickname, String avatar, String phone);

    /**
     * 删除用户（逻辑删除，管理后台使用）。
     * <p>
     * 不能删除当前登录账号；删除时同步清理家庭关系：将其从所有家庭中移除，
     * 其创建的家庭若还有其他成员则转让创建者，否则解散该家庭。
     * 同时释放账号/手机号/微信标识等唯一字段，便于同一微信或手机号重新注册使用。
     *
     * @param userId     待删除用户ID
     * @param operatorId 操作人（当前登录管理员）用户ID
     */
    void deleteUser(Long userId, Long operatorId);

    /**
     * 用户登录，校验账号密码并更新最近登录时间。
     *
     * @param username 登录账号
     * @param password 明文密码
     * @return 登录成功的用户
     */
    User login(String username, String password);

    /**
     * 管理员登录后台，校验账号密码并确认角色为 ADMIN。
     *
     * @param username 登录账号
     * @param password 明文密码
     * @return 登录成功的管理员用户
     */
    User loginAdmin(String username, String password);

    /**
     * 微信小程序登录：按 openid（或 unionid）匹配用户，不存在则自动创建，并更新最近登录时间。
     *
     * @param openid   微信小程序 openid
     * @param unionid  微信开放平台 unionid，可为空
     * @param nickname 微信昵称，可为空
     * @param avatar   微信头像地址，可为空
     * @return 登录成功的用户
     */
    User loginByWechat(String openid, String unionid, String nickname, String avatar);

    /**
     * 分页查询用户，支持按账号/昵称/手机号模糊搜索。
     *
     * @param keyword 搜索关键词，可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 用户分页结果
     */
    IPage<User> pageUsers(String keyword, long page, long size);

    /**
     * 根据用户 ID 集合批量查询用户，返回 ID -> 用户 的映射。
     *
     * @param ids 用户 ID 集合
     * @return 用户映射，不存在的 ID 不会出现在结果中
     */
    Map<Long, User> mapByIds(Collection<Long> ids);

    /**
     * 更新用户的当前家庭ID（传 null 表示清空）。
     *
     * @param userId   用户ID
     * @param familyId 当前家庭ID，可为空
     */
    void updateCurrentFamilyId(Long userId, Long familyId);
}
