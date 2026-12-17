package com.familymenu.web.controller;

import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.UserProfileUpdateRequest;
import com.familymenu.web.storage.AvatarStorageService;
import com.familymenu.web.vo.AvatarVo;
import com.familymenu.web.vo.UserVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 小程序端个人资料接口：上传头像、修改昵称与手动绑定手机号。
 */
@Tag(name = "小程序个人资料接口")
@RestController
@RequestMapping("/app/users")
public class AppUserController {

    private final UserService userService;

    private final AvatarStorageService avatarStorageService;

    public AppUserController(UserService userService, AvatarStorageService avatarStorageService) {
        this.userService = userService;
        this.avatarStorageService = avatarStorageService;
    }

    @Operation(summary = "上传头像")
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<AvatarVo> uploadAvatar(@RequestPart(value = "file", required = false) MultipartFile file) {
        String relativePath = avatarStorageService.store(file);
        return Result.success(new AvatarVo(avatarStorageService.toPublicUrl(relativePath)));
    }

    @Operation(summary = "更新个人资料")
    @PutMapping("/profile")
    public Result<UserVo> updateProfile(@Valid @RequestBody UserProfileUpdateRequest request) {
        User user = userService.updateProfile(
                UserContext.getUserId(),
                request.getNickname(),
                request.getAvatar(),
                request.getPhone());
        return Result.success(UserVo.from(user));
    }
}
