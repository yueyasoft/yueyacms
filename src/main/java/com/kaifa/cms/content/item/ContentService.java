package com.kaifa.cms.content.item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.field.CategoryFieldService;
import com.kaifa.cms.content.field.FileSource;
import com.kaifa.cms.content.field.FieldValueConverter;
import com.kaifa.cms.content.field.FieldView;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.content.file.FileUsageService;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;

/**
 * 内容的业务规则：分页列表、保存前检查、发布（要审核的角色是提交审核）、审核通过、退回、下线、置顶、
 * 删除（先放进回收站，可以恢复、彻底删除）、移动到同类型的别的栏目。
 * 每个方法都要先说明是哪个栏目：内容存在栏目的数据表里，栏目自己的字段按栏目里的定义检查和保存。
 * 大栏目和它的下级栏目共用一张表，每条内容记着自己属于哪个栏目。大栏目的列表页连下级栏目的内容一起列，
 * 别的读写都只管这个栏目自己的内容。
 * 内容保存、删除时，顺带更新图片使用登记和标签。内容的全部信息只存在栏目自己的数据表里，别处不另存一份。
 */
@Service
public class ContentService {

    private static final int PAGE_SIZE = 20;
    public static final int TITLE_MAX_LENGTH = 50;
    public static final int SUBTITLE_MAX_LENGTH = 15;
    public static final int DESCRIPTION_MAX_LENGTH = 500;
    public static final int AUTHOR_MAX_LENGTH = 50;
    public static final int KEYWORDS_MAX_LENGTH = 300;
    public static final int SOURCE_MAX_LENGTH = 100;
    public static final int URL_MAX_LENGTH = 500;
    private static final String NOT_FOUND_MESSAGE = "内容不存在，可能已被删除";
    private static final String NOT_PENDING_MESSAGE = "内容不存在，或者不是待审核状态";

    private final ContentMapper contentMapper;
    private final CategoryFieldService fieldService;
    private final FieldValueConverter converter;
    private final FileUsageService fileUsage;
    private final TagService tagService;
    private final TableSchema schema;

    public ContentService(ContentMapper contentMapper,
            CategoryFieldService fieldService, FieldValueConverter converter, FileUsageService fileUsage,
            TagService tagService, TableSchema schema) {
        this.schema = schema;
        this.contentMapper = contentMapper;
        this.fieldService = fieldService;
        this.converter = converter;
        this.fileUsage = fileUsage;
        this.tagService = tagService;
    }

    /** 后台用：这个栏目的内容列表里（大栏目连下级栏目）各种状态的内容各有多少条，"状态 → 条数" */
    public Map<Integer, Long> statusCounts(Category category) {
        return statusCounts(shownOf(category));
    }

    /** 后台用：这几个栏目里各种状态的内容各有多少条，"状态 → 条数"。共用一张表的栏目一次数完 */
    public Map<Integer, Long> statusCounts(List<Category> categories) {
        Map<String, List<Integer>> idsByTable = new LinkedHashMap<>();
        for (Category category : categories) {
            idsByTable.computeIfAbsent(category.getTableName(), key -> new ArrayList<>()).add(category.getId());
        }
        Map<Integer, Long> counts = new HashMap<>();
        for (Map.Entry<String, List<Integer>> entry : idsByTable.entrySet()) {
            for (StatusCount row : contentMapper.countEachStatus(entry.getKey(), entry.getValue())) {
                counts.merge(row.getStatus(), row.getTotal(), Long::sum);
            }
        }
        return counts;
    }

    /** 后台用：栏目的内容列表里符合条件的内容中的一页，页码超出范围时自动收到有效范围内 */
    public PageResult<Content> page(Category category, ContentFilter filter, int page) {
        List<Integer> ids = categoryIds(category);
        long total = contentMapper.count(category.getTableName(), ids, filter);
        int validPage = PageResult.clampPage(page, PAGE_SIZE, total);
        List<Content> items = contentMapper.findPage(category.getTableName(), ids, filter,
                PageResult.offset(validPage, PAGE_SIZE), PAGE_SIZE);
        return new PageResult<>(attach(category, items), validPage, PAGE_SIZE, total);
    }

    /** 取一条内容的基本信息，不含栏目自己的字段；没有返回 null */
    public Content find(Category category, long id) {
        Content content = contentMapper.findById(category.getTableName(), category.getId(), id);
        return content == null ? null : attach(category, content);
    }

    /** 取一条内容的全部信息，包括栏目自己的字段；没有返回 null */
    public Content findWithFields(Category category, long id) {
        Content content = find(category, id);
        if (content != null) {
            content.setFields(loadFields(category, content, fields(category)));
        }
        return content;
    }

    /**
     * 前台用：栏目里已发布的内容中的一页，每条都带着栏目自己的全部字段。
     * 大栏目的栏目页把下级栏目的内容也一起列出来
     */
    public PageResult<Content> publishedPage(Category category, int page, int pageSize) {
        List<Integer> ids = categoryIds(category);
        long total = contentMapper.countPublished(category.getTableName(), ids);
        int validPage = PageResult.clampPage(page, pageSize, total);
        List<Content> items = contentMapper.findPublishedPage(category.getTableName(), ids,
                PageResult.offset(validPage, pageSize), pageSize);
        return new PageResult<>(attach(category, items), validPage, pageSize, total);
    }

    /**
     * 按"哪个栏目的第几号"把一批已发布的内容取出来，顺序和 refs 一样。categories 是这些内容可能属于的栏目，
     * 不在其中的栏目的内容会被跳过。每条内容都带着它所在栏目自己的全部字段（产品的型号价格、软件的下载地址……），
     * 所以模板里跨栏目调用内容时也能用 item.fields.字段代号 取到。
     */
    public List<Content> byRefs(List<ContentRef> refs, List<Category> categories) {
        return byRefs(refs, categories, true);
    }

    /** 和 byRefs 一样，只是不管发没发布都取（后台全站搜索用） */
    public List<Content> byRefsAnyStatus(List<ContentRef> refs, List<Category> categories) {
        return byRefs(refs, categories, false);
    }

    private List<Content> byRefs(List<ContentRef> refs, List<Category> categories, boolean publishedOnly) {
        Map<Integer, Category> categoryById = new HashMap<>();
        for (Category category : categories) {
            categoryById.put(category.getId(), category);
        }
        Map<Integer, List<Long>> idsByCategory = new LinkedHashMap<>();
        for (ContentRef ref : refs) {
            if (categoryById.containsKey(ref.getCategoryId())) {
                idsByCategory.computeIfAbsent(ref.getCategoryId(), key -> new ArrayList<>()).add(ref.getContentId());
            }
        }
        Map<String, Content> found = new HashMap<>();
        for (Map.Entry<Integer, List<Long>> entry : idsByCategory.entrySet()) {
            Category category = categoryById.get(entry.getKey());
            List<Content> contents = publishedOnly
                    ? contentMapper.findPublishedByIds(category.getTableName(), List.of(category.getId()), entry.getValue())
                    : contentMapper.findByIds(category.getTableName(), List.of(category.getId()), entry.getValue());
            for (Content content : attach(category, contents)) {
                found.put(entry.getKey() + ":" + content.getId(), content);
            }
        }
        // 按 refs 给的顺序排好；没取到的（比如刚好被下线了）就跳过
        List<Content> result = new ArrayList<>();
        for (ContentRef ref : refs) {
            Content content = found.get(ref.getCategoryId() + ":" + ref.getContentId());
            if (content != null) {
                result.add(content);
            }
        }
        return result;
    }

    /**
     * 前台用：取一条已发布的内容，包括栏目自己的字段；没有或者没发布返回 null。
     */
    public Content findPublished(Category category, long id) {
        Content content = findForDisplay(category, id);
        return content == null || !content.isPublished() ? null : content;
    }

    /**
     * 取一条内容拿去显示，包括栏目自己的字段，不管它发没发布（后台预览用）；没有返回 null。
     * 带排版的正文在这里再过滤一遍，保证模板里原样输出是安全的。
     */
    public Content findForDisplay(Category category, long id) {
        Content content = find(category, id);
        if (content == null) {
            return null;
        }
        List<CategoryField> fields = fields(category);
        content.setFields(converter.safeForDisplay(fields, loadFields(category, content, fields)));
        return content;
    }

    /** 栏目自己（不含下级栏目）已发布的内容有多少条，也就是有多少个内容页 */
    public long countPublished(Category category) {
        return contentMapper.countPublished(category.getTableName(), List.of(category.getId()));
    }

    /** 栏目页上要列的已发布内容有多少条：大栏目连下级栏目的一起算（category 要带着 children） */
    public long countListed(Category category) {
        return contentMapper.countPublished(category.getTableName(), categoryIds(category));
    }

    /** 生成网站地图用：栏目里已发布内容的编号和发布时间，从小到大，只要比 afterId 大的，一次最多 limit 个 */
    public List<ContentRef> publishedRefsAfter(Category category, long afterId, int limit) {
        return contentMapper.findPublishedRefsAfter(category.getTableName(), List.of(category.getId()), afterId,
                limit);
    }

    /**
     * 整批生成内容页用：栏目里这一批已发布内容一次取出来，每条带着栏目自己的全部字段（带排版的过滤过，模板里原样输出是安全的），
     * 再配上每条的上一篇、下一篇。ids 是 publishedIdsAfter 取出的一段，编号从小到大、中间没有缺的已发布内容。
     * 取的时候已经不是已发布的不在里面
     */
    public PublishedBatch publishedBatch(Category category, List<Long> ids) {
        if (ids.isEmpty()) {
            return new PublishedBatch(List.of(), null, null);
        }
        List<Content> contents = new ArrayList<>(attach(category,
                contentMapper.findPublishedByIds(category.getTableName(), List.of(category.getId()), ids)));
        if (contents.isEmpty()) {
            return new PublishedBatch(contents, null, null);
        }
        contents.sort(Comparator.comparing(Content::getId));
        Content before = previousPublished(category, contents.get(0).getId());
        Content after = nextPublished(category, contents.get(contents.size() - 1).getId());
        return new PublishedBatch(contents, before, after);
    }

    /** 生成静态页面用：栏目里已发布内容的编号，从小到大，只要比 afterId 大的，一次最多 limit 个 */
    public List<Long> publishedIdsAfter(Category category, long afterId, int limit) {
        return contentMapper.findPublishedIdsAfter(category.getTableName(), List.of(category.getId()), afterId,
                limit);
    }

    /** 前台用：上一篇，也就是同一个栏目里比这条早的已发布内容中离它最近的一条；没有返回 null */
    public Content previousPublished(Category category, long id) {
        Content content = contentMapper.findPreviousPublished(category.getTableName(), List.of(category.getId()),
                id);
        return content == null ? null : attach(category, content);
    }

    /** 前台用：下一篇，也就是同一个栏目里比这条晚的已发布内容中离它最近的一条；没有返回 null */
    public Content nextPublished(Category category, long id) {
        Content content = contentMapper.findNextPublished(category.getTableName(), List.of(category.getId()), id);
        return content == null ? null : attach(category, content);
    }

    /** 栏目的全部字段，按排序数字从小到大。下级栏目和上级共用一张表，用上级的字段 */
    public List<CategoryField> fields(Category category) {
        return fieldService.list(category.fieldOwnerId());
    }

    /** 前台模板用：把 findPublished 取出的内容的栏目字段，整理成好直接显示的样子 */
    public List<FieldView> fieldViews(Category category, Content content) {
        return fieldViews(fields(category), content);
    }

    /** 和上面一样，栏目的字段已经取好了（整批生成时一批内容共用一份） */
    public List<FieldView> fieldViews(List<CategoryField> fields, Content content) {
        return converter.views(fields, content.getFields());
    }

    /** 后台表单用：把内容已保存的栏目字段变成填回表单的文字，"字段英文代号 → 文字" */
    public Map<String, String> fieldTexts(List<CategoryField> fields, Content content) {
        return converter.formTexts(fields, content.getFields());
    }

    /** 后台表单保存出错时用：把刚才提交的文字原样填回表单，"字段英文代号 → 文字" */
    public Map<String, String> fieldTextsFromRaw(List<CategoryField> fields, Map<String, String> rawFields) {
        return converter.formTextsFromRaw(fields, rawFields);
    }

    /**
     * 新增或修改内容，content 里没有编号就是新增。rawFields 是表单提交的栏目字段，"字段英文代号 → 文字"；
     * tagText 是表单里填的标签，多个用逗号隔开。
     * publish 为 true 时保存后发布；为 false 时新内容存为草稿，旧内容状态不变。
     * review 为 true 表示保存的人所在的角色要审核：发布变成提交审核；改的是已经上线的内容，改完撤下来变回待审核。
     */
    @Transactional
    public void save(Category category, Content content, Map<String, String> rawFields, String tagText,
            boolean publish, boolean review) {
        save(category, content, rawFields, tagText, publish, review,
                FileSource.uploaded(keptExternalFileUrls(category, content)));
    }

    /**
     * 发布接口用：新增一条内容。和后台保存是同一段，只有一处不同：
     * 缩略图、图片字段、附件字段只收外链（以 http:// 或 https:// 开头的完整网址），不认本站上传的地址。
     */
    @Transactional
    public void saveFromApi(Category category, Content content, Map<String, String> rawFields, String tagText,
            boolean publish) {
        content.setId(null);
        save(category, content, rawFields, tagText, publish, false, FileSource.external());
    }

    /** 修改已有的内容时，它附件字段里原来就存着的外链地址（可以原样留着）；新内容没有 */
    private Set<String> keptExternalFileUrls(Category category, Content content) {
        Content stored = content.getId() == null ? null : findWithFields(category, content.getId());
        if (stored == null) {
            return Set.of();
        }
        return converter.externalFileUrls(fields(category), stored.getFields());
    }

    private void save(Category category, Content content, Map<String, String> rawFields, String tagText,
            boolean publish, boolean review, FileSource source) {
        content.setTitle(content.getTitle() == null ? "" : content.getTitle().trim());
        content.setAuthor(TextInput.trimToNull(content.getAuthor()));
        content.setCover(TextInput.trimToNull(content.getCover()));
        if (content.getCover() != null) {
            converter.checkImage("缩略图", content.getCover(), source);
        }
        if (content.getTitle().isEmpty()) {
            throw new BusinessException("请填写标题");
        }
        TextInput.checkLength("标题", content.getTitle(), TITLE_MAX_LENGTH);
        TextInput.checkLength("作者", content.getAuthor(), AUTHOR_MAX_LENGTH);
        content.setSubtitle(TextInput.trimToNull(content.getSubtitle()));
        content.setKeywords(TextInput.trimToNull(content.getKeywords()));
        content.setDescription(TextInput.trimToNull(content.getDescription()));
        content.setSource(TextInput.trimToNull(content.getSource()));
        content.setSourceUrl(TextInput.trimToNull(content.getSourceUrl()));
        TextInput.checkLength("副标题", content.getSubtitle(), SUBTITLE_MAX_LENGTH);
        TextInput.checkLength("关键词", content.getKeywords(), KEYWORDS_MAX_LENGTH);
        TextInput.checkLength("描述", content.getDescription(), DESCRIPTION_MAX_LENGTH);
        TextInput.checkLength("来源", content.getSource(), SOURCE_MAX_LENGTH);
        if (content.getSourceUrl() != null) {
            TextInput.checkUrl("来源网址", content.getSourceUrl(), URL_MAX_LENGTH);
        }
        List<CategoryField> fields = fields(category);
        Map<String, Object> values = converter.parseAll(fields, rawFields, source);
        List<String> tagNames = tagService.parseNames(tagText);
        String table = category.getTableName();
        content.setFolder(folderFor(category, content));
        if (content.getId() == null) {
            contentMapper.insert(table, category.getId(), content, new ArrayList<>(values.keySet()),
                    new ArrayList<>(values.values()));
        } else if (contentMapper.update(table, category.getId(), content, values) == 0) {
            throw new BusinessException(NOT_FOUND_MESSAGE);
        }
        attach(category, content);
        content.setFields(values);
        List<String> textsWithImages = new ArrayList<>(converter.textsWithImages(fields, values));
        textsWithImages.add(content.getCover());
        fileUsage.record(category, content.getId(), textsWithImages);
        tagService.setContentTags(category, content.getId(), tagNames);
        // 要审核的人改了已经上线的内容：撤下来重新审核（不是已上线的这一句什么都不改）
        boolean withdrawn = review && contentMapper.backToReview(table, category.getId(), content.getId()) > 0;
        if (publish && !withdrawn) {
            publish(category, content.getId(), review);
        }
    }

    /**
     * 这条内容的目录名。只有专题内容有，别的类型一律是 null。
     * 没填就用第一个关键词的拼音首字母，栏目里已经有了就在后面加 2、3……（和平精英 → hpjy、hpjy2）；
     * 手动填了的照填的用，和别的专题重名就报错。
     */
    private String folderFor(Category category, Content content) {
        if (!BuiltInCategoryTypes.SPECIAL_CODE.equals(category.getTypeCode())) {
            return null;
        }
        List<String> words = SpecialFolder.words(content.getKeywords());
        if (words.isEmpty()) {
            throw new BusinessException("请填写关键词");
        }
        String table = category.getTableName();
        long ownId = content.getId() == null ? 0 : content.getId();
        String typed = TextInput.trimToNull(content.getFolder());
        if (typed != null) {
            if (!SpecialFolder.isValid(typed)) {
                throw new BusinessException("目录名只能用小写字母和数字，最多 " + SpecialFolder.MAX_LENGTH + " 个字符");
            }
            if (contentMapper.countFolder(table, category.getId(), typed, ownId) > 0) {
                throw new BusinessException("目录名「" + typed + "」已经被这个栏目里别的专题用了");
            }
            return typed;
        }
        String base = SpecialFolder.initials(words.get(0));
        if (base.isEmpty()) {
            throw new BusinessException("关键词「" + words.get(0) + "」取不出拼音首字母，请手动填写目录名");
        }
        String folder = base;
        for (int number = 2; contentMapper.countFolder(table, category.getId(), folder, ownId) > 0; number++) {
            folder = base + number;
        }
        return folder;
    }

    /**
     * 这个专题栏目里关键词含有 words 中任意一个词（整个词相同才算）的已发布专题的编号。
     * 调用栏目里的内容变了以后，用它找出要重新生成的专题页
     */
    public List<Long> publishedIdsByKeywords(Category category, Collection<String> words) {
        if (words.isEmpty()) {
            return List.of();
        }
        return contentMapper.findPublishedIdsByKeywords(category.getTableName(), category.getId(), words);
    }

    /** 发布。review 为 true（发布的人所在的角色要审核）时是提交审核：变成待审核，审核通过以前网站上看不到 */
    public void publish(Category category, long id, boolean review) {
        if (review) {
            if (contentMapper.submitForReview(category.getTableName(), category.getId(), id) == 0) {
                throw new BusinessException("内容不存在、已经发布了，或者在回收站里（要先恢复）");
            }
        } else if (contentMapper.publish(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException("内容不存在，或者在回收站里（要先恢复）");
        }
    }

    /** 审核通过：待审核的内容上线 */
    public void approve(Category category, long id) {
        if (contentMapper.approve(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException(NOT_PENDING_MESSAGE);
        }
    }

    /** 退回：待审核的内容变回草稿，改好了再提交 */
    public void reject(Category category, long id) {
        if (contentMapper.reject(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException(NOT_PENDING_MESSAGE);
        }
    }

    /** 下线 */
    public void offline(Category category, long id) {
        if (contentMapper.offline(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException("内容不存在，或者不是已发布状态");
        }
    }

    /** 给一条内容打上或去掉一个记号（置顶、推荐、头条） */
    public void setMark(Category category, long id, ContentMark mark, boolean on) {
        if (contentMapper.updateMark(category.getTableName(), category.getId(), mark.getColumn(), id, on) == 0) {
            throw new BusinessException(NOT_FOUND_MESSAGE);
        }
    }

    /** 删除内容：放进回收站，网站上看不到了。图片使用登记、打的标签都留着，恢复时原样回来 */
    public void delete(Category category, long id) {
        if (contentMapper.moveToRecycleBin(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException("内容不存在，或者已经在回收站里了");
        }
    }

    /** 这个栏目回收站里的全部内容，带着栏目的名称，最近放进去的在前 */
    public List<Content> deletedOf(Category category) {
        return attach(category, contentMapper.findDeleted(category.getTableName(), categoryIds(category)));
    }

    /** 从回收站恢复：直接上线；review 为 true（恢复的人所在的角色要审核）时变成待审核 */
    public void restore(Category category, long id, boolean review) {
        int status = review ? Content.STATUS_PENDING : Content.STATUS_PUBLISHED;
        if (contentMapper.restore(category.getTableName(), category.getId(), id, status) == 0) {
            throw new BusinessException("内容不存在，或者不在回收站里");
        }
    }

    /** 彻底删除回收站里的内容，图片使用登记、打的标签一起去掉。删了就找不回来了 */
    @Transactional
    public void purge(Category category, long id) {
        if (contentMapper.purge(category.getTableName(), category.getId(), id) == 0) {
            throw new BusinessException("内容不存在，或者不在回收站里");
        }
        fileUsage.clear(category, id);
        tagService.clearContentTags(category, id);
    }

    /**
     * 把一条内容移到同一个站点里同类型的另一个栏目，返回它在新栏目里的编号。
     * 大栏目和它的下级栏目共用一个表，在这两者之间移只是改它属于哪个栏目，编号不变；
     * 在两个不共表的栏目之间移，就在新栏目里另起一个编号。
     * 状态、浏览量、发布时间照原样；标签、用图片的记录跟过去。回收站里的不能移动。
     */
    @Transactional
    public long move(Category from, long id, Category to) {
        Content content = contentMapper.findById(from.getTableName(), from.getId(), id);
        if (content == null) {
            throw new BusinessException(NOT_FOUND_MESSAGE);
        }
        if (content.isDeleted()) {
            throw new BusinessException("回收站里的内容不能移动，请先恢复");
        }
        long newId = id;
        if (from.getTableName().equals(to.getTableName())) {
            contentMapper.setCategory(to.getTableName(), id, from.getId(), to.getId());
        } else {
            List<String> targetColumns = schema.columns(to.getTableName());
            List<String> columns = schema.columns(from.getTableName()).stream()
                    .filter(column -> !"id".equals(column) && !"category_id".equals(column))
                    .filter(targetColumns::contains)
                    .toList();
            contentMapper.copyRow(from.getTableName(), to.getTableName(), from.getId(), columns, id);
            newId = contentMapper.lastInsertId();
            contentMapper.setCategory(to.getTableName(), newId, 0, to.getId());
            contentMapper.delete(from.getTableName(), from.getId(), id);
        }
        tagService.moveContentTags(from, id, to, newId);
        fileUsage.move(from, id, to, newId);
        return newId;
    }

    /** 读一条内容在栏目自己那些字段里的值；还没填过的字段值是 null */
    private Map<String, Object> loadFields(Category category, Content content, List<CategoryField> fields) {
        Map<String, Object> values = new LinkedHashMap<>();
        if (fields.isEmpty()) {
            return values;
        }
        List<String> columns = fields.stream().map(CategoryField::getCode).toList();
        Map<String, Object> row = contentMapper.findFields(category.getTableName(), content.getCategoryId(),
                content.getId(), columns);
        for (CategoryField field : fields) {
            Object stored = row == null ? null : row.get(field.getCode());
            values.put(field.getCode(), converter.fromDatabase(field, stored));
        }
        return values;
    }

    /** 内容的数据表里记着它属于哪个栏目，读出来以后在这里把栏目名称、网址那一套填上 */
    private Content attach(Category category, Content content) {
        Category owner = ownerOf(category, content.getCategoryId());
        content.setCategoryId(owner.getId());
        content.setCategoryName(owner.getName());
        content.setCategoryCode(owner.getCode());
        content.setContentFolder(owner.getContentFolder());
        return content;
    }

    /**
     * 一批内容：每条按它自己属于的栏目填上栏目名称、网址，再填上那个栏目自己的字段。
     * 大栏目的列表页里混着下级栏目的内容，各用各的字段和网址
     */
    private List<Content> attach(Category category, List<Content> contents) {
        if (contents.isEmpty()) {
            return contents;
        }
        Map<Integer, Category> owners = new HashMap<>();
        for (Category shown : shownOf(category)) {
            owners.put(shown.getId(), shown);
        }
        for (Content content : contents) {
            attach(category, content);
        }
        Map<Integer, List<Long>> idsByCategory = new LinkedHashMap<>();
        for (Content content : contents) {
            idsByCategory.computeIfAbsent(content.getCategoryId(), key -> new ArrayList<>()).add(content.getId());
        }
        for (Map.Entry<Integer, List<Long>> entry : idsByCategory.entrySet()) {
            Category owner = owners.get(entry.getKey());
            if (owner == null) {
                continue;
            }
            fillFields(category, owner, entry.getValue(), contents);
        }
        return contents;
    }

    /** 给一批内容填上某个栏目自己的字段，一次查出来。带排版的字段过滤过危险代码，模板里原样输出是安全的 */
    private void fillFields(Category category, Category owner, List<Long> ids, List<Content> contents) {
        List<CategoryField> fields = fields(owner);
        if (fields.isEmpty()) {
            return;
        }
        List<String> columns = fields.stream().map(CategoryField::getCode).toList();
        Map<Long, Map<String, Object>> rows = new HashMap<>();
        for (Map<String, Object> row : contentMapper.findFieldsByIds(category.getTableName(), List.of(owner.getId()),
                ids, columns)) {
            rows.put(((Number) row.get("id")).longValue(), row);
        }
        for (Content content : contents) {
            if (!ids.contains(content.getId())) {
                continue;
            }
            Map<String, Object> row = rows.get(content.getId());
            Map<String, Object> values = new LinkedHashMap<>();
            for (CategoryField field : fields) {
                values.put(field.getCode(),
                        converter.fromDatabase(field, row == null ? null : row.get(field.getCode())));
            }
            content.setFields(converter.safeForDisplay(fields, values));
        }
    }

    /** 这条内容属于的栏目：在列表里按内容记的栏目编号找；找不到说明数据对不上，报错 */
    private Category ownerOf(Category category, Integer categoryId) {
        if (categoryId == null || categoryId.equals(category.getId())) {
            return category;
        }
        return shownOf(category).stream().filter(shown -> categoryId.equals(shown.getId())).findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "内容记的栏目编号 " + categoryId + " 不是栏目「" + category.getName() + "」或它的下级栏目"));
    }

    /** 这个栏目的列表页要列的栏目：大栏目是自己加下级栏目，下级栏目只有自己 */
    private List<Category> shownOf(Category category) {
        List<Category> shown = new ArrayList<>();
        shown.add(category);
        shown.addAll(category.getChildren());
        return shown;
    }

    /** 这个栏目的列表页要列哪几个栏目的内容（栏目编号） */
    private List<Integer> categoryIds(Category category) {
        return shownOf(category).stream().map(Category::getId).toList();
    }
}
