package com.kaifa.cms.front;

import java.util.List;
import java.util.Map;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.item.PublishedBatch;
import com.kaifa.cms.content.tag.Tag;

/**
 * 整批生成时一批内容页要用的东西，一次备好（见 FrontPages.prepareContents）：
 * category 是这些内容所在的栏目，templateFile 是它的内容模板，fields 是栏目的字段，
 * contents 是这批内容和它们的上一篇、下一篇，tags 是"内容编号 → 它的标签"（没打标签的不在里面）。
 */
public record ContentPageBatch(Category category, String templateFile, List<CategoryField> fields,
        PublishedBatch contents, Map<Long, List<Tag>> tags) {
}
