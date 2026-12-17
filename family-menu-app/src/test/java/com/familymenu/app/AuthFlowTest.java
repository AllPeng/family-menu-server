package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.mapper.UserMapper;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import com.familymenu.web.security.JwtTokenProvider;
import com.familymenu.web.vo.UserVo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户认证流程测试：创建用户、登录、JWT 生成与解析。
 * <p>
 * 使用 @Transactional 保证测试数据回滚，不污染数据库。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class AuthFlowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void createUserLoginAndParseToken() {
        String username = "smoke_user_" + System.nanoTime();

        User registered = userService.createUser(username, "secret123", "冒烟用户", null);
        assertThat(registered.getId()).isNotNull();
        assertThat(registered.getPassword()).isNotEqualTo("secret123");
        assertThat(registered.getRole()).isEqualTo(User.ROLE_USER);

        User loggedIn = userService.login(username, "secret123");
        assertThat(loggedIn.getId()).isEqualTo(registered.getId());
        assertThat(loggedIn.getLastLoginAt()).isNotNull();

        String token = jwtTokenProvider.generateToken(loggedIn.getId(), username);
        assertThat(jwtTokenProvider.parseUserId(token)).isEqualTo(loggedIn.getId());
    }

    @Test
    void duplicateUsernameShouldBeRejected() {
        String username = "smoke_dup_" + System.nanoTime();
        userService.createUser(username, "secret123", "冒烟用户", null);

        assertThatThrownBy(() -> userService.createUser(username, "secret123", "冒烟用户", null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.USER_ALREADY_EXISTS.getCode());
    }

    @Test
    void loginWithWrongPasswordShouldBeRejected() {
        String username = "smoke_wrong_" + System.nanoTime();
        userService.createUser(username, "secret123", "冒烟用户", null);

        assertThatThrownBy(() -> userService.login(username, "wrong-password"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS.getCode());
    }

    @Test
    void adminLoginShouldRequireAdminRole() {
        String username = "smoke_admin_" + System.nanoTime();
        User created = userService.createUser(username, "secret123", "普通用户", null);

        // 普通用户不允许登录后台管理
        assertThatThrownBy(() -> userService.loginAdmin(username, "secret123"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.ADMIN_ONLY.getCode());

        // 提升为管理员后可以登录
        User update = new User();
        update.setId(created.getId());
        update.setRole(User.ROLE_ADMIN);
        userMapper.updateById(update);

        User admin = userService.loginAdmin(username, "secret123");
        assertThat(admin.getRole()).isEqualTo(User.ROLE_ADMIN);
        assertThat(admin.getLastLoginAt()).isNotNull();
    }

    @Test
    void createAdminShouldCreateAdminRoleAndLogin() {
        String username = "smoke_newadmin_" + System.nanoTime();

        User created = userService.createAdmin(username, "secret123", "新管理员", null);
        assertThat(created.getId()).isNotNull();
        assertThat(created.getRole()).isEqualTo(User.ROLE_ADMIN);
        assertThat(created.getOpenid()).isNull();

        User admin = userService.loginAdmin(username, "secret123");
        assertThat(admin.getId()).isEqualTo(created.getId());
        assertThat(admin.getRole()).isEqualTo(User.ROLE_ADMIN);
    }

    @Test
    void userVoShouldExposeLoginType() {
        String openid = "wx_login_type_" + System.nanoTime();
        User wechatUser = userService.loginByWechat(openid, null, null, null);
        UserVo wechatVo = UserVo.from(wechatUser);
        assertThat(wechatVo.getLoginType()).isEqualTo("WECHAT");
        assertThat(wechatVo.getUsername()).isNull();
        assertThat(wechatVo.getPhone()).isNull();

        User accountUser = userService.createUser("smoke_type_" + System.nanoTime(), "secret123", "账号用户", null);
        assertThat(UserVo.from(accountUser).getLoginType()).isEqualTo("ACCOUNT");
    }

    @Test
    void wechatLoginShouldCreateUserAndReuseByOpenid() {
        String openid = "wx_openid_" + System.nanoTime();

        User first = userService.loginByWechat(openid, null, "微信小明", "https://avatar.example/a.png");
        assertThat(first.getId()).isNotNull();
        assertThat(first.getOpenid()).isEqualTo(openid);
        assertThat(first.getUsername()).isNull();
        assertThat(first.getPassword()).isNull();
        assertThat(first.getRole()).isEqualTo(User.ROLE_USER);
        assertThat(first.getNickname()).isEqualTo("微信小明");
        assertThat(first.getAvatar()).isEqualTo("https://avatar.example/a.png");
        assertThat(first.getLastLoginAt()).isNotNull();

        // 再次登录返回同一用户，未传昵称/头像时保留原值
        User second = userService.loginByWechat(openid, null, null, null);
        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(second.getNickname()).isEqualTo("微信小明");
        assertThat(second.getAvatar()).isEqualTo("https://avatar.example/a.png");

        User persisted = userMapper.selectById(first.getId());
        assertThat(persisted.getOpenid()).isEqualTo(openid);
        assertThat(persisted.getNickname()).isEqualTo("微信小明");
    }

    @Test
    void wechatLoginShouldUseDefaultNickname() {
        String openid = "wx_default_" + System.nanoTime();

        User user = userService.loginByWechat(openid, null, "  ", null);
        assertThat(user.getNickname()).isEqualTo("微信用户");
    }

    @Test
    void wechatLoginShouldBindOpenidByUnionid() {
        String unionid = "wx_unionid_" + System.nanoTime();
        String openid = "wx_bound_" + System.nanoTime();
        User created = userService.createUser("wx_bind_" + System.nanoTime(), "secret123", "老用户", null);
        User update = new User();
        update.setId(created.getId());
        update.setUnionid(unionid);
        userMapper.updateById(update);

        User loginUser = userService.loginByWechat(openid, unionid, null, null);
        assertThat(loginUser.getId()).isEqualTo(created.getId());
        assertThat(loginUser.getOpenid()).isEqualTo(openid);

        User persisted = userMapper.selectById(created.getId());
        assertThat(persisted.getOpenid()).isEqualTo(openid);
    }

    @Test
    void wechatLoginShouldRejectDisabledUser() {
        String openid = "wx_disabled_" + System.nanoTime();
        User created = userService.loginByWechat(openid, null, null, null);
        User update = new User();
        update.setId(created.getId());
        update.setStatus(0);
        userMapper.updateById(update);

        assertThatThrownBy(() -> userService.loginByWechat(openid, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.USER_DISABLED.getCode());
    }

    @Test
    void wechatLoginShouldRejectBlankOpenid() {
        assertThatThrownBy(() -> userService.loginByWechat("  ", null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.WECHAT_LOGIN_FAILED.getCode());
    }

    @Test
    void invalidTokenShouldBeRejected() {
        assertThatThrownBy(() -> jwtTokenProvider.parseUserId("invalid-token"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TOKEN_INVALID.getCode());
    }

    @Test
    void pageUsersShouldSupportKeywordAndPagination() {
        String prefix = "smoke_page_" + System.nanoTime() + "_";
        for (int i = 0; i < 3; i++) {
            userService.createUser(prefix + i, "secret123", "分页用户" + i, null);
        }

        IPage<User> firstPage = userService.pageUsers(prefix, 1, 2);
        assertThat(firstPage.getTotal()).isEqualTo(3);
        assertThat(firstPage.getPages()).isEqualTo(2);
        assertThat(firstPage.getRecords()).hasSize(2);
        assertThat(firstPage.getRecords())
                .allSatisfy(user -> assertThat(user.getUsername()).startsWith(prefix));

        IPage<User> secondPage = userService.pageUsers(prefix, 2, 2);
        assertThat(secondPage.getRecords()).hasSize(1);
    }
}
