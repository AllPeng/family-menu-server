package com.familymenu.common.api;

import java.util.List;
import lombok.Getter;

/**
 * 统一分页响应对象。
 *
 * @param <T> 分页记录类型
 */
@Getter
public class PageResult<T> {

    /**
     * 当前页数据
     */
    private final List<T> records;

    /**
     * 总记录数
     */
    private final long total;

    /**
     * 当前页码
     */
    private final long current;

    /**
     * 每页条数
     */
    private final long size;

    /**
     * 总页数
     */
    private final long pages;

    private PageResult(List<T> records, long total, long current, long size, long pages) {
        this.records = records;
        this.total = total;
        this.current = current;
        this.size = size;
        this.pages = pages;
    }

    /**
     * 构建分页结果，自动计算总页数。
     *
     * @param records 当前页数据，为 null 时按空列表处理
     * @param total   总记录数
     * @param current 当前页码
     * @param size    每页条数
     */
    public static <T> PageResult<T> of(List<T> records, long total, long current, long size) {
        List<T> safeRecords = records == null ? List.of() : records;
        long safeTotal = Math.max(total, 0L);
        long pages = size <= 0 ? 0L : (safeTotal + size - 1) / size;
        return new PageResult<>(safeRecords, safeTotal, current, size, pages);
    }

    /**
     * 构建空分页结果。
     */
    public static <T> PageResult<T> empty(long current, long size) {
        return of(List.of(), 0L, current, size);
    }
}
