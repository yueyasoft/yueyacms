package com.kaifa.cms.content.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 后台内容列表上面的状态页签（和 WordPress 文章列表上面那一排"全部｜已发布｜草稿｜回收站"一样）：
 * 点哪个就只看哪种状态的内容，后面带着这种状态一共多少条。
 * status 是点了以后筛的状态，"全部"是 null；active 表示现在看的就是它。
 */
public record ContentStatusTab(Integer status, String label, long count, boolean active) {

    /**
     * 排好的一排页签。counts 是"状态 → 条数"（见 ContentService.statusCounts），current 是现在筛的状态，没筛是 null。
     * "全部"和内容列表没选状态时一样，不含回收站里的。
     */
    public static List<ContentStatusTab> of(Map<Integer, Long> counts, Integer current) {
        long all = 0;
        for (Map.Entry<Integer, Long> entry : counts.entrySet()) {
            if (entry.getKey() != Content.STATUS_DELETED) {
                all += entry.getValue();
            }
        }
        List<ContentStatusTab> tabs = new ArrayList<>();
        tabs.add(new ContentStatusTab(null, "全部", all, current == null));
        tabs.add(tab(Content.STATUS_PUBLISHED, "已发布", counts, current));
        tabs.add(tab(Content.STATUS_DRAFT, "草稿", counts, current));
        tabs.add(tab(Content.STATUS_PENDING, "待审核", counts, current));
        tabs.add(tab(Content.STATUS_OFFLINE, "已下线", counts, current));
        tabs.add(tab(Content.STATUS_DELETED, "回收站", counts, current));
        return tabs;
    }

    private static ContentStatusTab tab(int status, String label, Map<Integer, Long> counts, Integer current) {
        Long count = counts.get(status);
        return new ContentStatusTab(status, label, count == null ? 0 : count,
                current != null && current == status);
    }
}
