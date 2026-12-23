package com.kaifa.cms.generate;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.kaifa.cms.content.category.Category;

/**
 * 后台对一个栏目里的一条或几条内容做了改动（保存、发布、下线、置顶、删除……）。
 * 改动之前先把内容编号和它当时打的标签记在这里，改完以后凭它知道要重新生成哪些页面：
 * 标签要在改动之前记，因为改完或者删掉以后就查不到原来打过哪些标签了。
 * 同样要先记的还有两样：内容的标签名称和关键词里的词（凭它找出聚了这条内容的专题页），
 * 专题内容原来的目录名（目录名改了、内容彻底删了以后，凭它把原来的专题页删掉）。
 */
public class ContentChange {

    private final Category category;
    private final Set<Long> contentIds = new LinkedHashSet<>();
    private final Set<Long> tagIds = new LinkedHashSet<>();
    private final Set<String> words = new LinkedHashSet<>();
    /** 内容编号 → 改动之前的目录名，只有专题内容有 */
    private final Map<Long, String> oldFolders = new LinkedHashMap<>();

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

    Set<String> getWords() {
        return words;
    }

    Map<Long, String> getOldFolders() {
        return oldFolders;
    }
}
