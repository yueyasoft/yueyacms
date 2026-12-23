package com.kaifa.cms.content.tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.SiteTables;
import com.kaifa.cms.content.item.ContentRef;

/**
 * 标签的业务规则：给内容打标签、后台的标签列表、改名、删除，以及按标签找已发布的内容。
 * 标签的名称记在每个站点自己的标签表里，哪条内容打了哪个标签记在每个站点自己的标签关系表里（见 SiteTables）。
 */
@Service
public class TagService {

    private static final int PAGE_SIZE = 30;
    private static final int NAME_MAX_LENGTH = 30;
    /** 一条内容最多打几个标签 */
    private static final int MAX_TAGS_PER_CONTENT = 10;
    /** 隔开多个标签的标点：逗号、句号、点、顿号、分号，中文英文的都算 */
    private static final String SEPARATORS = "[,，.。、;；\\r\\n]+";
    private static final String MISSING_MESSAGE = "标签不存在，可能已被删除";

    private final TagMapper tagMapper;
    private final SiteTables siteTables;

    public TagService(TagMapper tagMapper, SiteTables siteTables) {
        this.tagMapper = tagMapper;
        this.siteTables = siteTables;
    }

    /** 后台用：站点的标签列表中的一页 */
    public PageResult<Tag> page(int siteId, int page) {
        long total = tagMapper.count(siteTables.tag(siteId));
        int validPage = PageResult.clampPage(page, PAGE_SIZE, total);
        List<Tag> items = tagMapper.findPage(siteTables.tag(siteId), siteTables.tagRelation(siteId),
                PageResult.offset(validPage, PAGE_SIZE), PAGE_SIZE);
        return new PageResult<>(items, validPage, PAGE_SIZE, total);
    }

    /** 站点的全部标签（生成静态页面时给每个标签生成标签页用） */
    public List<Tag> all(int siteId) {
        return tagMapper.findAll(siteTables.tag(siteId));
    }

    /** 没有这个标签返回 null */
    public Tag find(int siteId, long id) {
        return tagMapper.findById(siteTables.tag(siteId), id);
    }

    /** 按名称找站点里的标签，没有返回 null */
    public Tag findByName(int siteId, String name) {
        return tagMapper.findByName(siteTables.tag(siteId), name);
    }

    /** 一条内容的全部标签 */
    public List<Tag> tagsOf(Category category, long contentId) {
        return tagMapper.findByContent(siteTables.tag(category.getSiteId()), relation(category),
                category.getId(), contentId);
    }

    /**
     * 一批内容各自的全部标签，"内容编号 → 标签"，每条内容的标签和 tagsOf 取出来的一样、顺序也一样；
     * 没打标签的内容不在里面。整批生成内容页时一次查出一批，不一条一条查
     */
    public Map<Long, List<Tag>> tagsOfContents(Category category, Collection<Long> contentIds) {
        Map<Long, List<Tag>> result = new HashMap<>();
        if (contentIds.isEmpty()) {
            return result;
        }
        for (Map<String, Object> row : tagMapper.findByContents(siteTables.tag(category.getSiteId()),
                relation(category), category.getId(), contentIds)) {
            Tag tag = new Tag();
            tag.setId(((Number) row.get("id")).longValue());
            tag.setName((String) row.get("name"));
            result.computeIfAbsent(((Number) row.get("content_id")).longValue(), key -> new ArrayList<>()).add(tag);
        }
        return result;
    }

    /** 一条内容的标签写成用逗号隔开的一行字，填进表单的输入框 */
    public String tagText(Category category, long contentId) {
        return String.join("，", tagsOf(category, contentId).stream().map(Tag::getName).toList());
    }

    /** 把表单里填的一行标签拆成一个一个的名字，去掉重复的；有不合规则的就报错。保存内容之前先用它检查 */
    public List<String> parseNames(String text) {
        Set<String> names = new LinkedHashSet<>();
        for (String part : (text == null ? "" : text).split(SEPARATORS)) {
            String name = part.trim();
            if (name.isEmpty()) {
                continue;
            }
            TextInput.checkLength("每个标签", name, NAME_MAX_LENGTH);
            names.add(name);
        }
        if (names.size() > MAX_TAGS_PER_CONTENT) {
            throw new BusinessException("一条内容最多打 " + MAX_TAGS_PER_CONTENT + " 个标签");
        }
        return new ArrayList<>(names);
    }

    /** 把一条内容的标签换成这些。站点里还没有的标签会自动新建 */
    @Transactional
    public void setContentTags(Category category, long contentId, List<String> names) {
        String tags = siteTables.tag(category.getSiteId());
        String relation = relation(category);
        tagMapper.deleteRelationsByContent(relation, category.getId(), contentId);
        if (names.isEmpty()) {
            return;
        }
        List<Long> tagIds = new ArrayList<>();
        for (String name : names) {
            tagMapper.insertIfMissing(tags, name);
            tagIds.add(tagMapper.findByName(tags, name).getId());
        }
        tagMapper.insertRelations(relation, category.getId(), contentId, tagIds);
    }

    /** 内容移到了同一个站点的别的栏目（编号也变了）：标签关系跟过去 */
    public void moveContentTags(Category from, long fromId, Category to, long toId) {
        tagMapper.moveContentRelations(relation(from), from.getId(), fromId, to.getId(), toId);
    }

    /** 内容被删除后，去掉它的标签关系（标签本身留着） */
    public void clearContentTags(Category category, long contentId) {
        tagMapper.deleteRelationsByContent(relation(category), category.getId(), contentId);
    }

    /**
     * 给标签改名。新名字和站点里另一个标签一样时，两个标签合成一个：
     * 这个标签下的内容全部并过去，这个标签删掉。返回最后留下来的那个标签。
     */
    @Transactional
    public Tag rename(int siteId, long id, String newName) {
        String tags = siteTables.tag(siteId);
        Tag tag = tagMapper.findById(tags, id);
        if (tag == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        String name = TextInput.trimToNull(newName);
        if (name == null) {
            throw new BusinessException("请填写标签名称");
        }
        if (name.split(SEPARATORS, -1).length > 1) {
            throw new BusinessException("标签名称里不能有逗号、句号、点、顿号、分号");
        }
        TextInput.checkLength("标签名称", name, NAME_MAX_LENGTH);
        Tag sameName = tagMapper.findByName(tags, name);
        if (sameName != null && !sameName.getId().equals(id)) {
            String relation = siteTables.tagRelation(siteId);
            tagMapper.moveRelations(relation, id, sameName.getId());
            // 两个标签都打过的内容并不过去（已经在那边了），剩下的关系跟着这个标签一起删
            tagMapper.deleteRelationsByTag(relation, id);
            tagMapper.delete(tags, id);
            return sameName;
        }
        tagMapper.rename(tags, id, name);
        tag.setName(name);
        return tag;
    }

    /** 删除标签，内容上打的这个标签一起去掉，内容本身不受影响 */
    @Transactional
    public Tag delete(int siteId, long id) {
        String tags = siteTables.tag(siteId);
        Tag tag = tagMapper.findById(tags, id);
        if (tag == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        tagMapper.deleteRelationsByTag(siteTables.tagRelation(siteId), id);
        tagMapper.delete(tags, id);
        return tag;
    }

    /**
     * 前台用：打了这个标签、已发布、而且在指定的几个栏目里的内容中的一页。categories 是同一个站点的栏目。
     * 结果里每一项是"哪个栏目的第几号"，新发布的在前；内容本身由调用的地方再去各栏目的表里取。
     */
    public PageResult<ContentRef> publishedPage(long tagId, List<Category> categories, int page, int pageSize) {
        if (categories.isEmpty()) {
            return new PageResult<>(List.of(), 1, pageSize, 0);
        }
        String relation = relation(categories.get(0));
        long total = tagMapper.countPublished(relation, tagId, categories);
        int validPage = PageResult.clampPage(page, pageSize, total);
        List<ContentRef> refs = tagMapper.findPublishedPage(relation, tagId, categories,
                PageResult.offset(validPage, pageSize), pageSize);
        return new PageResult<>(refs, validPage, pageSize, total);
    }

    /** 这个栏目所在站点的标签关系表 */
    private String relation(Category category) {
        return siteTables.tagRelation(category.getSiteId());
    }
}
