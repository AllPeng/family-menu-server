package com.familymenu.web.vo;

import com.familymenu.business.recipe.entity.RecipeStep;
import lombok.Getter;

/**
 * 菜谱步骤视图对象。
 */
@Getter
public class RecipeStepVo {

    private final Long id;

    private final Integer stepNo;

    private final String title;

    private final String content;

    private final Integer duration;

    private final String imageUrl;

    private RecipeStepVo(Long id, Integer stepNo, String title, String content,
                         Integer duration, String imageUrl) {
        this.id = id;
        this.stepNo = stepNo;
        this.title = title;
        this.content = content;
        this.duration = duration;
        this.imageUrl = imageUrl;
    }

    public static RecipeStepVo from(RecipeStep step) {
        return new RecipeStepVo(
                step.getId(),
                step.getStepNo(),
                step.getTitle(),
                step.getContent(),
                step.getDuration(),
                step.getImageUrl());
    }
}
