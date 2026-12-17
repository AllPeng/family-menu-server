package com.familymenu.web.controller;

import com.familymenu.business.task.entity.FamilyTask;
import com.familymenu.business.task.service.TaskService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.TaskCreateRequest;
import com.familymenu.web.vo.AppTaskVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端家庭任务接口，仅家庭成员可访问。
 */
@Tag(name = "小程序家庭任务接口")
@RestController
@RequestMapping("/app/families/{familyId}/tasks")
public class AppTaskController {

    private final TaskService taskService;
    private final UserService userService;

    public AppTaskController(TaskService taskService, UserService userService) {
        this.taskService = taskService;
        this.userService = userService;
    }

    @Operation(summary = "家庭任务列表")
    @GetMapping
    public Result<List<AppTaskVo>> listTasks(@PathVariable("familyId") Long familyId) {
        List<FamilyTask> tasks = taskService.listTasks(familyId, UserContext.getUserId());
        Set<Long> userIds = tasks.stream()
                .flatMap(task -> Stream.of(task.getCreatorId(), task.getAssigneeId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userService.mapByIds(userIds);
        return Result.success(tasks.stream().map(task -> AppTaskVo.from(task, userMap)).toList());
    }

    @Operation(summary = "发布家庭任务")
    @PostMapping
    public Result<AppTaskVo> createTask(
            @PathVariable("familyId") Long familyId,
            @Valid @RequestBody TaskCreateRequest request) {
        FamilyTask task = taskService.createTask(
                familyId,
                UserContext.getUserId(),
                request.getTaskType(),
                request.getTitle(),
                request.getRemark(),
                request.getRecipeId());
        return Result.success(toVo(task));
    }

    @Operation(summary = "领取家庭任务")
    @PostMapping("/{taskId}/claim")
    public Result<AppTaskVo> claimTask(
            @PathVariable("familyId") Long familyId,
            @PathVariable("taskId") Long taskId) {
        return Result.success(toVo(taskService.claimTask(familyId, UserContext.getUserId(), taskId)));
    }

    @Operation(summary = "完成家庭任务（仅领取人）")
    @PostMapping("/{taskId}/complete")
    public Result<AppTaskVo> completeTask(
            @PathVariable("familyId") Long familyId,
            @PathVariable("taskId") Long taskId) {
        return Result.success(toVo(taskService.completeTask(familyId, UserContext.getUserId(), taskId)));
    }

    @Operation(summary = "取消家庭任务（仅发布人）")
    @PostMapping("/{taskId}/cancel")
    public Result<AppTaskVo> cancelTask(
            @PathVariable("familyId") Long familyId,
            @PathVariable("taskId") Long taskId) {
        return Result.success(toVo(taskService.cancelTask(familyId, UserContext.getUserId(), taskId)));
    }

    private AppTaskVo toVo(FamilyTask task) {
        Set<Long> userIds = Stream.of(task.getCreatorId(), task.getAssigneeId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return AppTaskVo.from(task, userService.mapByIds(userIds));
    }
}
