package com.familymenu.business.task.service;

import com.familymenu.business.task.entity.FamilyTask;
import java.util.List;

/**
 * 家庭任务服务。
 */
public interface TaskService {

    /**
     * 查询家庭全部任务，按发布时间倒序。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @return 任务列表
     */
    List<FamilyTask> listTasks(Long familyId, Long operatorId);

    /**
     * 发布家庭任务（家庭成员均可发布）。
     *
     * @param familyId   家庭ID
     * @param creatorId  发布人用户ID（须为家庭有效成员）
     * @param taskType   任务类型：COOKING/SHOPPING
     * @param title      任务标题，做菜任务关联菜谱时可为空并默认取菜谱名称
     * @param remark     备注，可为空
     * @param recipeId   关联菜谱ID，可为空（须为已发布菜谱）
     * @return 创建成功的任务
     */
    FamilyTask createTask(Long familyId, Long creatorId, String taskType, String title,
                          String remark, Long recipeId);

    /**
     * 领取待领取的任务，不能领取自己发布的任务。
     *
     * @param familyId   家庭ID
     * @param operatorId 领取人用户ID（须为家庭有效成员）
     * @param taskId     任务ID
     * @return 领取后的任务
     */
    FamilyTask claimTask(Long familyId, Long operatorId, Long taskId);

    /**
     * 完成已领取的任务，仅领取人可操作。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param taskId     任务ID
     * @return 完成后的任务
     */
    FamilyTask completeTask(Long familyId, Long operatorId, Long taskId);

    /**
     * 取消任务，仅发布人可操作，已完成或已取消的任务不可取消。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param taskId     任务ID
     * @return 取消后的任务
     */
    FamilyTask cancelTask(Long familyId, Long operatorId, Long taskId);
}
