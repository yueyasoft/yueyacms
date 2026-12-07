package com.kaifa.cms.generate;

import java.util.LinkedHashSet;
import java.util.Set;

import com.kaifa.cms.content.category.Category;

/**
 * 后台对一个栏目里的一条或几条内容做了改动（保存、发布、下线、置顶、删除……）。
 * 改动之前先把内容编号和它当时打的标签记在这里，改完以后凭它知道要重新生成哪些页面：
 * 标签要在改动之前记，因为改完或者删掉以后就查不到原来打过哪些标签了。
 */
public class ContentChange {

    private final Category category;
    private final Set<Long> contentIds = new LinkedHashSet<>();
    private final Set<Long> tagIds = new LinkedHashSet<>();

    ContentChange(Category category) {
        this.category = category;
    }

    Category getCategory() {
        return category;
    }

    Set<Long> getContentIds() {
        return contentIds;
    }

    Set<Long> getTagIds() {
        return tagIds;
    }
}
