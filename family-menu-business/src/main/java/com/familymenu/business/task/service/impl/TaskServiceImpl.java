package com.familymenu.business.task.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.mapper.RecipeMapper;
import com.familymenu.business.task.entity.FamilyTask;
import com.familymenu.business.task.mapper.FamilyTaskMapper;
import com.familymenu.business.task.service.TaskService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 家庭任务服务实现。
 */
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final FamilyTaskMapper familyTaskMapper;
    private final FamilyService familyService;
    private final RecipeMapper recipeMapper;

    private static final Set<String> TASK_TYPES = Set.of(
            FamilyTask.TYPE_COOKING, FamilyTask.TYPE_SHOPPING);

    private static final int MAX_TITLE_LENGTH = 100;

    private static final int MAX_REMARK_LENGTH = 500;

    @Override
    public List<FamilyTask> listTasks(Long familyId, Long operatorId) {
        familyService.requireActiveMember(familyId, operatorId);
        return familyTaskMapper.selectList(Wrappers.<FamilyTask>lambdaQuery()
                .eq(FamilyTask::getFamilyId, familyId)
                .orderByDesc(FamilyTask::getCreatedAt)
                .orderByDesc(FamilyTask::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyTask createTask(Long familyId, Long creatorId, String taskType, String title,
                                 String remark, Long recipeId) {
        familyService.requireActiveMember(familyId, creatorId);
        String normalizedType = normalizeTaskType(taskType);

        Recipe recipe = null;
        if (recipeId != null) {
            recipe = recipeMapper.selectById(recipeId);
            if (recipe == null) {
                throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
            }
            if (!Integer.valueOf(Recipe.STATUS_PUBLISHED).equals(recipe.getStatus())) {
                throw new BusinessException(ErrorCode.RECIPE_NOT_PUBLISHED);
            }
        }

        String normalizedTitle = normalizeTitle(title, recipe);
        String normalizedRemark = normalizeRemark(remark);

        FamilyTask task = new FamilyTask();
        task.setFamilyId(familyId);
        task.setRecipeId(recipeId);
        task.setTaskType(normalizedType);
        task.setTitle(normalizedTitle);
        task.setStatus(FamilyTask.STATUS_PENDING);
        task.setCreatorId(creatorId);
        task.setRemark(normalizedRemark);
        familyTaskMapper.insert(task);
        return familyTaskMapper.selectById(task.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyTask claimTask(Long familyId, Long operatorId, Long taskId) {
        familyService.requireActiveMember(familyId, operatorId);
        FamilyTask task = requireTask(familyId, taskId);
        if (operatorId.equals(task.getCreatorId())) {
            throw new BusinessException(ErrorCode.TASK_CANNOT_CLAIM_SELF);
        }
        if (!Integer.valueOf(FamilyTask.STATUS_PENDING).equals(task.getStatus())) {
            if (Integer.valueOf(FamilyTask.STATUS_ACCEPTED).equals(task.getStatus())) {
                throw new BusinessException(ErrorCode.TASK_ALREADY_CLAIMED);
            }
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "当前任务状态不可领取");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = familyTaskMapper.update(null, Wrappers.<FamilyTask>lambdaUpdate()
                .eq(FamilyTask::getId, taskId)
                .eq(FamilyTask::getStatus, FamilyTask.STATUS_PENDING)
                .set(FamilyTask::getAssigneeId, operatorId)
                .set(FamilyTask::getStatus, FamilyTask.STATUS_ACCEPTED)
                .set(FamilyTask::getAcceptedAt, now));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TASK_ALREADY_CLAIMED);
        }
        task.setAssigneeId(operatorId);
        task.setStatus(FamilyTask.STATUS_ACCEPTED);
        task.setAcceptedAt(now);
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyTask completeTask(Long familyId, Long operatorId, Long taskId) {
        familyService.requireActiveMember(familyId, operatorId);
        FamilyTask task = requireTask(familyId, taskId);
        if (!Integer.valueOf(FamilyTask.STATUS_ACCEPTED).equals(task.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "仅已领取的任务可完成");
        }
        if (!operatorId.equals(task.getAssigneeId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅领取人可完成任务");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = familyTaskMapper.update(null, Wrappers.<FamilyTask>lambdaUpdate()
                .eq(FamilyTask::getId, taskId)
                .eq(FamilyTask::getStatus, FamilyTask.STATUS_ACCEPTED)
                .set(FamilyTask::getStatus, FamilyTask.STATUS_COMPLETED)
                .set(FamilyTask::getCompletedAt, now));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "任务状态已变化，请刷新后重试");
        }
        task.setStatus(FamilyTask.STATUS_COMPLETED);
        task.setCompletedAt(now);
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FamilyTask cancelTask(Long familyId, Long operatorId, Long taskId) {
        familyService.requireActiveMember(familyId, operatorId);
        FamilyTask task = requireTask(familyId, taskId);
        if (!operatorId.equals(task.getCreatorId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅发布人可取消任务");
        }
        if (Integer.valueOf(FamilyTask.STATUS_COMPLETED).equals(task.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "已完成的任务不能取消");
        }
        if (Integer.valueOf(FamilyTask.STATUS_CANCELLED).equals(task.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "任务已取消");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = familyTaskMapper.update(null, Wrappers.<FamilyTask>lambdaUpdate()
                .eq(FamilyTask::getId, taskId)
                .in(FamilyTask::getStatus, FamilyTask.STATUS_PENDING, FamilyTask.STATUS_ACCEPTED)
                .set(FamilyTask::getStatus, FamilyTask.STATUS_CANCELLED)
                .set(FamilyTask::getCancelledAt, now));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, "任务状态已变化，请刷新后重试");
        }
        task.setStatus(FamilyTask.STATUS_CANCELLED);
        task.setCancelledAt(now);
        return task;
    }

    private FamilyTask requireTask(Long familyId, Long taskId) {
        FamilyTask task = familyTaskMapper.selectById(taskId);
        if (task == null || !familyId.equals(task.getFamilyId())) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        return task;
    }

    private String normalizeTaskType(String taskType) {
        String normalized = taskType == null ? "" : taskType.trim().toUpperCase(Locale.ROOT);
        if (!TASK_TYPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.TASK_TYPE_INVALID);
        }
        return normalized;
    }

    private String normalizeTitle(String title, Recipe recipe) {
        String normalized = title == null ? "" : title.trim();
        if (normalized.isEmpty() && recipe != null) {
            normalized = recipe.getName() == null ? "" : recipe.getName().trim();
        }
        if (normalized.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务标题不能为空");
        }
        if (normalized.length() > MAX_TITLE_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务标题不能超过 100 个字符");
        }
        return normalized;
    }

    private String normalizeRemark(String remark) {
        if (!StringUtils.hasText(remark)) {
            return null;
        }
        String normalized = remark.trim();
        if (normalized.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务备注不能超过 500 个字符");
        }
        return normalized;
    }
}
