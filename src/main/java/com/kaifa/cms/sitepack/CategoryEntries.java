package com.kaifa.cms.sitepack;

import org.springframework.stereotype.Component;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;

/**
 * 栏目和包里的栏目记录互相转换。整站包、栏目包都用这一份，导出写什么、导入怎么认，两种包完全一样。
 */
@Component
public class CategoryEntries {

    private final BuiltInCategoryTypes builtInTypes;

    public CategoryEntries(BuiltInCategoryTypes builtInTypes) {
        this.builtInTypes = builtInTypes;
    }

    /** 栏目写成包里的记录。单页栏目没有内容模板，不写 */
    public SitePackage.CategoryEntry entryOf(Category category) {
        SitePackage.CategoryEntry entry = new SitePackage.CategoryEntry();
        entry.setName(category.getName());
        entry.setCode(category.getCode());
        entry.setParentCode(category.getParentCode());
        entry.setTypeCode(category.getTypeCode());
        entry.setTitle(category.getTitle());
        entry.setKeywords(category.getKeywords());
        entry.setDescription(category.getDescription());
        entry.setSort(category.getSort());
        entry.setVisible(category.isVisible());
        entry.setPageSize(category.getPageSize());
        entry.setListTemplate(category.getListTemplate());
        entry.setDetailTemplate(builtInTypes.isSinglePage(category.getTypeCode()) ? null : category.getDetailTemplate());
        return entry;
    }

    /**
     * 包里的记录变成要建的栏目（还没存）。英文代号去掉前后空格；每页条数没填或填了 0，用默认的条数。
     * 上级栏目、类型、表名由建栏目的地方另外定。
     */
    public Category categoryOf(int siteId, SitePackage.CategoryEntry entry) {
        Category category = new Category();
        category.setSiteId(siteId);
        category.setName(entry.getName());
        category.setCode(entry.getCode() == null ? "" : entry.getCode().trim());
        category.setTitle(entry.getTitle());
        category.setKeywords(entry.getKeywords());
        category.setDescription(entry.getDescription());
        category.setSort(entry.getSort());
        category.setVisible(entry.isVisible());
        category.setPageSize(entry.getPageSize() > 0 ? entry.getPageSize() : Category.DEFAULT_PAGE_SIZE);
        category.setListTemplate(emptyToNull(entry.getListTemplate()));
        category.setDetailTemplate(emptyToNull(entry.getDetailTemplate()));
        return category;
    }

    private static String emptyToNull(String text) {
        return text == null || text.isEmpty() ? null : text;
    }
}
