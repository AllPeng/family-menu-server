package com.familymenu.web.controller;

import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.Result;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.LoginRequest;
import com.familymenu.web.dto.WxLoginRequest;
import com.familymenu.web.security.JwtTokenProvider;
import com.familymenu.web.vo.LoginVo;
import com.familymenu.web.vo.UserVo;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "认证接口")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;

    private final JwtTokenProvider jwtTokenProvider;

    private final WechatMiniAppClient wechatMiniAppClient;

    public AuthController(UserService userService, JwtTokenProvider jwtTokenProvider,
                          WechatMiniAppClient wechatMiniAppClient) {
        this.userService = userService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.wechatMiniAppClient = wechatMiniAppClient;
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginVo> login(@Valid @RequestBody LoginRequest request) {
        User user = userService.loginAdmin(request.getUsername(), request.getPassword());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        return Result.success(new LoginVo(token, UserVo.from(user)));
    }

    @Operation(summary = "微信小程序登录")
    @PostMapping("/wx-login")
    public Result<LoginVo> wxLogin(@Valid @RequestBody WxLoginRequest request) {
        WechatSession session = wechatMiniAppClient.code2Session(request.getCode());
        User user = userService.loginByWechat(
                session.getOpenid(), session.getUnionid(), request.getNickname(), request.getAvatarUrl());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        return Result.success(new LoginVo(token, UserVo.from(user)));
    }

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public Result<UserVo> me() {
        User user = userService.getById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return Result.success(UserVo.from(user));
    }
}
