package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.UserCreateRequest;
import com.familymenu.web.vo.UserVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（管理后台使用）。
 */
@Tag(name = "用户管理接口")
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "新增管理员")
    @PostMapping
    public Result<UserVo> createUser(@Valid @RequestBody UserCreateRequest request) {
        User user = userService.createAdmin(
                request.getUsername(),
                request.getPassword(),
                request.getNickname(),
                request.getPhone());
        return Result.success(UserVo.from(user));
    }

    @Operation(summary = "分页查询用户")
    @GetMapping
    public Result<PageResult<UserVo>> pageUsers(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        IPage<User> userPage = userService.pageUsers(keyword, page, size);
        List<UserVo> records = userPage.getRecords().stream()
                .map(UserVo::from)
                .toList();
        return Result.success(PageResult.of(
                records,
                userPage.getTotal(),
                userPage.getCurrent(),
                userPage.getSize()));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable("id") Long id) {
        userService.deleteUser(id, UserContext.getUserId());
        return Result.success();
    }
}
