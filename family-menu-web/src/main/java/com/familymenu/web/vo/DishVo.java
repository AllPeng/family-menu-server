package com.familymenu.web.vo;

import com.familymenu.business.dish.entity.Dish;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 菜品视图对象。
 */
@Getter
public class DishVo {

    private final Long id;

    private final String name;

    private final String category;

    private final String description;

    private final String coverUrl;

    private final Integer sort;

    /**
     * 状态：0下架，1上架
     */
    private final Integer status;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private DishVo(Long id, String name, String category, String description, String coverUrl,
                   Integer sort, Integer status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.coverUrl = coverUrl;
        this.sort = sort;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static DishVo from(Dish dish) {
        return new DishVo(
                dish.getId(),
                dish.getName(),
                dish.getCategory(),
                dish.getDescription(),
                dish.getCoverUrl(),
                dish.getSort(),
                dish.getStatus(),
                dish.getCreatedAt(),
                dish.getUpdatedAt());
    }
}
