package com.familymenu.web.vo;

import com.familymenu.business.task.entity.FamilyTask;
import com.familymenu.business.user.entity.User;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.Getter;

/**
 * 家庭任务视图对象。
 */
@Getter
public class AppTaskVo {

    private final Long id;

    private final Long familyId;

    private final String taskType;

    private final String title;

    private final String remark;

    private final Long recipeId;

    /**
     * 状态：0待领取，1已领取，2已完成，3已取消
     */
    private final Integer status;

    private final Long creatorId;

    private final String creatorName;

    private final String creatorAvatar;

    private final Long assigneeId;

    private final String assigneeName;

    private final String assigneeAvatar;

    private final LocalDateTime acceptedAt;

    private final LocalDateTime completedAt;

    private final LocalDateTime cancelledAt;

    private final LocalDateTime createdAt;

    private AppTaskVo(Long id, Long familyId, String taskType, String title, String remark,
                      Long recipeId, Integer status, Long creatorId, String creatorName,
                      String creatorAvatar, Long assigneeId, String assigneeName,
                      String assigneeAvatar, LocalDateTime acceptedAt, LocalDateTime completedAt,
                      LocalDateTime cancelledAt, LocalDateTime createdAt) {
        this.id = id;
        this.familyId = familyId;
        this.taskType = taskType;
        this.title = title;
        this.remark = remark;
        this.recipeId = recipeId;
        this.status = status;
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.creatorAvatar = creatorAvatar;
        this.assigneeId = assigneeId;
        this.assigneeName = assigneeName;
        this.assigneeAvatar = assigneeAvatar;
        this.acceptedAt = acceptedAt;
        this.completedAt = completedAt;
        this.cancelledAt = cancelledAt;
        this.createdAt = createdAt;
    }

    public static AppTaskVo from(FamilyTask task, Map<Long, User> userMap) {
        User creator = userMap.get(task.getCreatorId());
        User assignee = task.getAssigneeId() == null ? null : userMap.get(task.getAssigneeId());
        return new AppTaskVo(
                task.getId(),
                task.getFamilyId(),
                task.getTaskType(),
                task.getTitle(),
                task.getRemark(),
                task.getRecipeId(),
                task.getStatus(),
                task.getCreatorId(),
                creator == null ? null : creator.getNickname(),
                creator == null ? null : creator.getAvatar(),
                task.getAssigneeId(),
                assignee == null ? null : assignee.getNickname(),
                assignee == null ? null : assignee.getAvatar(),
                task.getAcceptedAt(),
                task.getCompletedAt(),
                task.getCancelledAt(),
                task.getCreatedAt());
    }
}
