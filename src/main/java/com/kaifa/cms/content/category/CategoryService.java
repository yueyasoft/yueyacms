package com.kaifa.cms.content.category;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.field.CategoryFieldMapper;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.content.field.TableSql;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteMapper;

/**
 * 栏目的业务规则。栏目最多两级：大栏目下面可以有下级栏目。
 * 大栏目固定对应一张数据表（名字以站点的域名开头），由程序算出来，不能选：新建时建表；改英文代号时表跟着改名；
 * 删除时表一起删（下面还有下级栏目时不能删）。下级栏目不建表，和上级共用一张表、一套字段，
 * 删下级栏目时只删它自己，表不动。
 * 栏目用哪个模板可以选，几个栏目可以共用一个，删栏目不删模板（见 CategoryTemplates）。
 * 单页栏目（不管大栏目还是下级栏目）的页面就是它的单页模板，不发内容，所以没有内容模板；大栏目是单页时不能有下级栏目。
 * 栏目字段的规则不在这里，在 CategoryFieldService。
 */
@Service
public class CategoryService {

    private static final int NAME_MAX_LENGTH = 100;
    private static final int TITLE_MAX_LENGTH = 200;
    private static final int KEYWORDS_MAX_LENGTH = 300;
    private static final int DESCRIPTION_MAX_LENGTH = 500;
    private static final int PAGE_SIZE_MAX = 100;
    /** 英文代号：小写字母或数字开头，只能含小写字母、数字、短横线，最长 50 个字符 */
    /** 栏目英文代号的规则：小写字母或数字开头，后面可以带短横线，1 到 50 个字符 */
    public static final Pattern CODE_PATTERN = Pattern.compile("[a-z0-9][a-z0-9-]{0,49}");
    private static final String CODE_USED_MESSAGE = "英文代号已被其他栏目使用";
    private static final String MISSING_MESSAGE = "栏目不存在，可能已被删除";
    /** 这些代号对应的网址已被程序自己占用（后台、样式文件、上传的图片、出错页、站点的样式、标签页、浏览量计数、发布接口、站内搜索），栏目不能用 */
    private static final Set<String> RESERVED_CODES = Set.of("admin", "assets", "upload", "error", "theme", "tag",
            "hit", "api", "search", "sitemap");

    private final CategoryMapper categoryMapper;
    private final CategoryFieldMapper fieldMapper;
    private final SiteMapper siteMapper;
    private final TableSchema schema;
    private final CategoryTemplates templates;
    private final BuiltInCategoryTypes builtInTypes;

    public CategoryService(CategoryMapper categoryMapper, CategoryFieldMapper fieldMapper, SiteMapper siteMapper,
            TableSchema schema, CategoryTemplates templates, BuiltInCategoryTypes builtInTypes) {
        this.categoryMapper = categoryMapper;
        this.fieldMapper = fieldMapper;
        this.siteMapper = siteMapper;
        this.schema = schema;
        this.templates = templates;
        this.builtInTypes = builtInTypes;
    }

    /** 这个栏目是不是单页：单页栏目不发内容，栏目页打开就是它的单页模板 */
    public boolean isSinglePage(Category category) {
        return builtInTypes.isSinglePage(category.getTypeCode());
    }

    /** 这个栏目是不是专题栏目：里面每条内容是一个专题页，按关键词把调用栏目里的内容聚到一起 */
    public boolean isSpecial(Category category) {
        return builtInTypes.isSpecial(category.getTypeCode());
    }

    /** 这个栏目类型是不是专题 */
    public boolean isSpecialType(String typeCode) {
        return builtInTypes.isSpecial(typeCode);
    }

    /** 这个栏目类型是不是单页 */
    public boolean isSinglePageType(String typeCode) {
        return builtInTypes.isSinglePage(typeCode);
    }

    /**
     * 站点的全部栏目：上下级排在一起，每个大栏目后面紧跟着它的下级栏目；同级之间按排序数字从小到大。
     * 后台的栏目列表、内容列表、选栏目都按这个顺序显示
     */
    public List<Category> list(int siteId) {
        List<Category> all = categoryMapper.findBySite(siteId);
        List<Category> ordered = new ArrayList<>();
        for (Category top : all) {
            if (top.isChild()) {
                continue;
            }
            ordered.add(top);
            all.stream().filter(child -> child.getParentId() == top.getId()).forEach(ordered::add);
        }
        // 上级认不出来的（数据乱了）也列出来，免得栏目看不见
        all.stream().filter(category -> !ordered.contains(category)).forEach(ordered::add);
        return ordered;
    }

    /** 站点里能发内容的栏目（去掉单页栏目），顺序和 list 一样 */
    public List<Category> writableList(int siteId) {
        return list(siteId).stream().filter(category -> !isSinglePage(category)).toList();
    }

    /**
     * 前台的导航用：设成"导航显示"的大栏目，每个大栏目的 children 里是它设成"导航显示"的下级栏目。
     * "导航显示"只管导航里有没有这个栏目，栏目页、内容页、调用、搜索、地图都不看它
     */
    public List<Category> navList(int siteId) {
        return tree(siteId, true);
    }

    /**
     * 前台用：站点的全部栏目，大栏目后面紧跟着它的下级栏目。大栏目的 children 是它的全部下级栏目，
     * 下级栏目的 parent 是它的大栏目。生成页面、调用内容、站内搜索、标签页、网站地图都用它
     */
    public List<Category> frontFlat(int siteId) {
        List<Category> flat = new ArrayList<>();
        for (Category top : tree(siteId, false)) {
            flat.add(top);
            flat.addAll(top.getChildren());
        }
        return flat;
    }

    /** 大栏目带着下级栏目。navOnly 为 true 时只要设成"导航显示"的 */
    private List<Category> tree(int siteId, boolean navOnly) {
        List<Category> all = categoryMapper.findBySite(siteId);
        List<Category> tops = new ArrayList<>();
        Map<Integer, Category> byId = new HashMap<>();
        for (Category category : all) {
            if (!category.isChild() && (!navOnly || category.isVisible())) {
                tops.add(category);
                byId.put(category.getId(), category);
            }
        }
        for (Category category : all) {
            Category parent = byId.get(category.getParentId());
            if (category.isChild() && parent != null && (!navOnly || category.isVisible())) {
                category.setParent(parent);
                parent.getChildren().add(category);
            }
        }
        return tops;
    }

    /** 没有这个栏目返回 null */
    public Category find(int siteId, int id) {
        return categoryMapper.findById(siteId, id);
    }

    /** 上级栏目；没有上级或者上级不在了返回 null */
    public Category parentOf(Category category) {
        return category.isChild() ? categoryMapper.findById(category.getSiteId(), category.getParentId()) : null;
    }

    /** 栏目列表里点开关：只改导航里显不显示，别的都不动。没有这个栏目返回 null */
    public Category setVisible(int siteId, int id, boolean visible) {
        Category category = categoryMapper.findById(siteId, id);
        if (category == null) {
            return null;
        }
        categoryMapper.updateVisible(siteId, id, visible);
        category.setVisible(visible);
        return category;
    }

    /** 没有这个栏目就报错 */
    public Category require(int siteId, int id) {
        Category category = categoryMapper.findById(siteId, id);
        if (category == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        return category;
    }

    /**
     * 栏目用的某个模板的文件名（带站点文件夹）。kind 是 SiteTemplateStore.LIST 或 DETAIL，文件还没有时先从默认模板复制一份。
     * 单页栏目只有一个单页模板（放在 LIST 的位置），没有内容模板：kind 是 DETAIL 时返回 null。
     */
    public String templateFile(Category category, String kind) {
        return templates.file(category, requireSite(category.getSiteId()).getPrefix(), kind);
    }

    /** 新增或修改栏目，category 里没有编号就是新增 */
    public void save(Category category) {
        String name = category.getName() == null ? "" : category.getName().trim();
        String code = category.getCode() == null ? "" : category.getCode().trim();
        category.setName(name);
        category.setCode(code);
        if (name.isEmpty()) {
            throw new BusinessException("请填写栏目名称");
        }
        TextInput.checkLength("栏目名称", name, NAME_MAX_LENGTH);
        category.setTitle(TextInput.trimToNull(category.getTitle()));
        category.setKeywords(TextInput.trimToNull(category.getKeywords()));
        category.setDescription(TextInput.trimToNull(category.getDescription()));
        TextInput.checkLength("网页标题", category.getTitle(), TITLE_MAX_LENGTH);
        TextInput.checkLength("搜索关键词", category.getKeywords(), KEYWORDS_MAX_LENGTH);
        TextInput.checkLength("栏目简介", category.getDescription(), DESCRIPTION_MAX_LENGTH);
        if (category.getPageSize() < 1 || category.getPageSize() > PAGE_SIZE_MAX) {
            throw new BusinessException("每页显示几条要填 1 到 " + PAGE_SIZE_MAX + " 之间的数字");
        }
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("英文代号只能用小写字母、数字和短横线，以字母或数字开头，最长 50 个字符");
        }
        if (RESERVED_CODES.contains(code)) {
            throw new BusinessException("英文代号 " + code + " 已被程序自己占用，请换一个");
        }
        int siteId = category.getSiteId();
        Integer id = category.getId();
        if (categoryMapper.countByCode(siteId, code, id == null ? 0 : id) > 0) {
            throw new BusinessException(CODE_USED_MESSAGE);
        }
        checkParent(category);
        Site site = requireSite(siteId);
        if (id == null) {
            create(site, category);
        } else {
            update(site, category);
        }
    }

    /**
     * 删除栏目。大栏目：它的数据表一起删，上面记的字段一起删；用的模板留着（可能别的栏目也在用），
     * 不要了到「模板管理」里删。下级栏目：只删它自己，数据表是和上级共用的，不动。
     * 大栏目下面还有下级栏目、或者栏目里还有内容（回收站里的也算）时不允许删除
     */
    public Category delete(int siteId, int id) {
        Category category = require(siteId, id);
        if (categoryMapper.countChildren(id) > 0) {
            throw new BusinessException("这个栏目下面还有下级栏目，请先删掉下级栏目，再删它");
        }
        if (schema.hasContent(category)) {
            throw new BusinessException("这个栏目里还有内容（回收站里的也算），请先删除这些内容，回收站里的要彻底删除");
        }
        if (categoryMapper.countBySource(id) > 0) {
            throw new BusinessException("有专题栏目在调用这个栏目的内容，请先把那个专题栏目改成调用别的栏目，或者先删掉它");
        }
        if (!category.isChild()) {
            schema.dropTable(category.getTableName());
            fieldMapper.deleteByCategory(id);
        }
        categoryMapper.delete(siteId, id);
        return category;
    }

    /**
     * 站点的前缀变了（老站点第一次填上域名）：把这个站点所有栏目的数据表改成新前缀开头（模板文件夹由站点那边整个改名）。
     * 先把所有新表名检查一遍，都没问题才开始改；改名只是换名字，不搬数据。
     * 已经是新名字的栏目会跳过，所以上次改到一半出错的，再来一遍能接着做完。
     */
    public void applySitePrefix(int siteId, String oldPrefix, String newPrefix) {
        // 下级栏目没有自己的表，跟着上级一起改
        List<Category> categories = categoryMapper.findBySite(siteId).stream()
                .filter(category -> !category.isChild()).toList();
        for (Category category : categories) {
            String newTable = TableSql.tableName(newPrefix, category.getCode());
            if (!newTable.equals(category.getTableName())) {
                checkTableName(newTable, "栏目「" + category.getName() + "」的英文代号");
            }
        }
        for (Category category : categories) {
            String newTable = TableSql.tableName(newPrefix, category.getCode());
            if (!newTable.equals(category.getTableName())) {
                schema.renameTable(category.getTableName(), newTable);
                categoryMapper.updateTableName(category.getId(), newTable);
                categoryMapper.updateChildrenTableName(category.getId(), newTable);
            }
        }
    }

    /**
     * 新建栏目：定好用哪两个模板（单独建一套的把文件准备好），记下栏目。
     * 大栏目建自己的数据表和字段；下级栏目用上级的数据表和字段，不建表
     */
    private void create(Site site, Category category) {
        if (site.getDomain() == null) {
            throw new BusinessException("这个站点还没有域名，请先到「站点管理」给它填上域名");
        }
        applySource(category);
        if (category.isChild()) {
            Category parent = require(category.getSiteId(), category.getParentId());
            templates.chooseChild(category, parent, site.getPrefix());
            category.setTableName(parent.getTableName());
            categoryMapper.insert(category);
            return;
        }
        String tableName = TableSql.tableName(site.getPrefix(), category.getCode());
        checkTableName(tableName, "英文代号");
        templates.choose(category, null, site.getPrefix());
        schema.createTable(tableName);
        category.setTableName(tableName);
        try {
            categoryMapper.insert(category);
        } catch (DuplicateKeyException e) {
            // 栏目没记上，刚建的空表也不留
            schema.dropTable(tableName);
            throw new BusinessException(CODE_USED_MESSAGE);
        }
    }

    /**
     * 修改栏目。类型和上级建好后不能换，表单里不交上来，用原来的。
     * 大栏目英文代号变了的话，数据表跟着改名，下级栏目也跟着记上新表名；下级栏目改英文代号只是网址变了，不动表。
     * 模板按表单里选的换（没选就不动）
     */
    private void update(Site site, Category category) {
        Category existing = require(category.getSiteId(), category.getId());
        category.setTypeCode(existing.getTypeCode());
        category.setParentId(existing.getParentId());
        applySource(category);
        templates.choose(category, existing, site.getPrefix());
        String oldCode = existing.getCode();
        String newCode = category.getCode();
        String tableName = existing.getTableName();
        boolean topCodeChanged = !existing.isChild() && !oldCode.equals(newCode);
        if (topCodeChanged) {
            tableName = TableSql.tableName(site.getPrefix(), newCode);
            checkTableName(tableName, "英文代号");
            schema.renameTable(existing.getTableName(), tableName);
            categoryMapper.updateChildrenTableName(existing.getId(), tableName);
        }
        category.setTableName(tableName);
        try {
            categoryMapper.update(category);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(CODE_USED_MESSAGE);
        }
    }

    /**
     * 定下专题栏目调用哪个栏目的内容，结果写回 category.sourceCategoryId；不是专题栏目的一律记 0。
     * 专题内容的网址是 /栏目/目录名/，和下级栏目的网址一个样子，所以专题栏目只能是大栏目、下面也不能有下级栏目。
     * 表单交上来的是栏目编号；导入的包里只有英文代号（sourceCode），就按代号找。
     * 没选、找不到、选的是单页或专题栏目，都报错
     */
    private void applySource(Category category) {
        if (!builtInTypes.isSpecial(category.getTypeCode())) {
            category.setSourceCategoryId(0);
            return;
        }
        if (category.isChild()) {
            throw new BusinessException("专题栏目只能是大栏目，不能放在别的栏目下面");
        }
        int siteId = category.getSiteId();
        int sourceId = category.getSourceCategoryId();
        if (sourceId == 0 && category.getSourceCode() != null && !category.getSourceCode().isBlank()) {
            Integer found = categoryMapper.findIdByCode(siteId, category.getSourceCode().trim());
            if (found == null) {
                throw new BusinessException("专题要调用的栏目（" + category.getSourceCode().trim() + "）不存在");
            }
            sourceId = found;
        }
        if (sourceId == 0) {
            throw new BusinessException("请选择专题调用哪个栏目的内容");
        }
        Category source = categoryMapper.findById(siteId, sourceId);
        if (source == null) {
            throw new BusinessException("选的调用栏目不存在，可能已被删除");
        }
        if (builtInTypes.isSinglePage(source.getTypeCode()) || builtInTypes.isSpecial(source.getTypeCode())) {
            throw new BusinessException("调用栏目要选能发内容的栏目，不能是单页栏目或专题栏目");
        }
        category.setSourceCategoryId(sourceId);
    }

    /**
     * 检查上级栏目：只能两级，上级得是同站点的大栏目，大栏目不能是单页，下级栏目的类型要和上级一样。
     * 建好后不能换上级，这里只管新建
     */
    private void checkParent(Category category) {
        if (!category.isChild()) {
            return;
        }
        Category parent = categoryMapper.findById(category.getSiteId(), category.getParentId());
        if (parent == null) {
            throw new BusinessException("选的上级栏目不存在，可能已被删除");
        }
        if (parent.isChild()) {
            throw new BusinessException("栏目只有两级，「" + parent.getName() + "」已经是下级栏目，不能再往下分");
        }
        if (builtInTypes.isSinglePage(parent.getTypeCode())) {
            throw new BusinessException("「" + parent.getName() + "」是单页栏目，单页栏目不能有下级栏目");
        }
        if (builtInTypes.isSpecial(parent.getTypeCode())) {
            throw new BusinessException("「" + parent.getName() + "」是专题栏目，专题栏目不能有下级栏目");
        }
        boolean singlePage = builtInTypes.isSinglePage(category.getTypeCode());
        if (category.getTypeCode() != null && !singlePage && !category.getTypeCode().equals(parent.getTypeCode())) {
            throw new BusinessException("下级栏目的类型要和上级「" + parent.getName() + "」一样，或者单独做一个单页栏目");
        }
    }

    /** 检查算出来的表名能不能用：不能太长，数据库里不能已经有同名的表。what 是提示里说"把什么改短" */
    private void checkTableName(String tableName, String what) {
        if (tableName.length() > TableSql.TABLE_NAME_MAX_LENGTH) {
            throw new BusinessException("数据表的名字是「域名_英文代号」，最长 " + TableSql.TABLE_NAME_MAX_LENGTH
                    + " 个字符，现在是 " + tableName.length() + " 个。请把" + what + "改短一些");
        }
        if (schema.tableExists(tableName)) {
            throw new BusinessException("数据库里已经有一张叫 " + tableName + " 的表了，请把" + what + "换一个");
        }
    }

    private Site requireSite(int siteId) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException("站点不存在，可能已被删除");
        }
        return site;
    }
}
