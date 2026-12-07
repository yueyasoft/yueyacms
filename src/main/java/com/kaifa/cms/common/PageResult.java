package com.kaifa.cms.common;

import java.util.List;

/**
 * 一页数据：这一页的记录，加上页码、每页条数、总条数。所有分页列表共用。
 */
public class PageResult<T> {

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final long total;

    public PageResult(List<T> items, int page, int pageSize, long total) {
        this.items = items;
        this.page = page;
        this.pageSize = pageSize;
        this.total = total;
    }

    /** 把页码收到有效范围内：小于 1 的当第 1 页，超过最后一页的当最后一页 */
    public static int clampPage(int page, int pageSize, long total) {
        return Math.max(1, Math.min(page, totalPages(pageSize, total)));
    }

    /** 这一页第一条记录在全部记录里的位置，从 0 算起 */
    public static int offset(int page, int pageSize) {
        return (page - 1) * pageSize;
    }

    private static int totalPages(int pageSize, long total) {
        return (int) Math.max(1, (total + pageSize - 1) / pageSize);
    }

    public List<T> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public long getTotal() {
        return total;
    }

    public int getTotalPages() {
        return totalPages(pageSize, total);
    }

    public boolean isHasPrevious() {
        return page > 1;
    }

    public boolean isHasNext() {
        return page < getTotalPages();
    }
}
