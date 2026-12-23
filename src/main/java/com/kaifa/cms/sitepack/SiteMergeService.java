package com.kaifa.cms.sitepack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.category.CategoryTemplates;
import com.kaifa.cms.content.field.SiteTableSql;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.front.ThemeFiles;
import com.kaifa.cms.sitepack.SiteImportPlan.Action;
import com.kaifa.cms.sitepack.SiteImportPlan.CategoryRow;
import com.kaifa.cms.sitepack.SiteImportPlan.ContentRow;
import com.kaifa.cms.sitepack.SiteImportPlan.FileRow;
import com.kaifa.cms.sitepack.SiteImportPlan.LinksRow;
import com.kaifa.cms.sitepack.SiteImportPlan.Selection;
import com.kaifa.cms.sitepack.SiteImportPlan.SettingRow;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.TemplateService;

import freemarker.template.Configuration;

/**
 * 整站包按差异导入（对标文件同步工具：先列差异、只导勾选的）。
 * 站点设置逐项比，栏目按英文代号比（再比设置和用的模板），模板、样式、上传的文件按文件名比内容。
 * 只写勾上的；站点里有、包里没有的都保留。
 * 内容按栏目整块替换：删掉站点里这个栏目的全部内容（连同它们的标签关系、图片使用记录），换成包里的，
 * 内容编号由数据库新给，标签按名称对上站点里的，没有就新建。友情链接同样整块替换。
 */
@Service
public class SiteMergeService {

    private static final String CHANGED = "站点或包和刚才列的清单对不上了，请重新上传";
    private static final String THEME_FOLDER = ThemeFiles.FOLDER;
    private static final String UPLOAD_FOLDER = "upload";

    private final SitePackageService packageService;
    private final SitePackageZip packageZip;
    private final SiteService siteService;
    private final CategoryService categoryService;
    private final CategoryTypeService typeService;
    private final BuiltInCategoryTypes builtInTypes;
    private final CategoryTemplates templates;
    private final CategoryEntries categoryEntries;
    private final SiteTemplateStore templateStore;
    private final TemplateService templateService;
    private final StaticStore staticStore;
    private final SiteDataTable siteData;
    private final Configuration freemarker;

    public SiteMergeService(SitePackageService packageService, SitePackageZip packageZip, SiteService siteService,
            CategoryService categoryService, CategoryTypeService typeService, BuiltInCategoryTypes builtInTypes,
            CategoryTemplates templates, CategoryEntries categoryEntries, SiteTemplateStore templateStore,
            TemplateService templateService, StaticStore staticStore, SiteDataTable siteData,
            Configuration freemarker) {
        this.packageService = packageService;
        this.packageZip = packageZip;
        this.siteService = siteService;
        this.categoryService = categoryService;
        this.typeService = typeService;
        this.builtInTypes = builtInTypes;
        this.templates = templates;
        this.categoryEntries = categoryEntries;
        this.templateStore = templateStore;
        this.templateService = templateService;
        this.staticStore = staticStore;
        this.siteData = siteData;
        this.freemarker = freemarker;
    }

    /** 导入的结果：导了几项设置、几个栏目、几个文件、几个栏目的内容、友情链接换没换 */
    public record Result(int settings, int categories, int files, int contents, boolean links) {
    }

    /** 读一个上传的整站包 */
    public SitePackage read(java.nio.file.Path zip) {
        return packageZip.read(zip);
    }

    /** 包和站点比一遍，什么都不写。包本身有问题直接报错 */
    public SiteImportPlan plan(int siteId, SitePackage pack) {
        Site site = packageService.requireSite(siteId);
        String prefix = site.getPrefix();
        packageService.checkCategories(pack);
        packageService.checkTemplates(pack);
        for (SitePackage.CategoryEntry entry : pack.getCategories()) {
            checkBound(entry, pack, prefix);
        }
        List<CategoryRow> categoryRows = categoryRows(siteId, pack);
        return new SiteImportPlan(settingRows(site, pack.getSite()), categoryRows, templateRows(prefix, pack),
                staticRows(prefix, pack.getThemeFiles(), THEME_FOLDER, true),
                staticRows(prefix, pack.getUploadFiles(), UPLOAD_FOLDER, false),
                contentRows(siteId, pack, categoryRows), linksRow(prefix, pack));
    }

    /** 照勾选的导入。先把勾选查一遍（栏目要用的模板、下级栏目的上级、内容所在的栏目都得在），有问题一样都不写 */
    public Result apply(int siteId, SitePackage pack, Selection selection) {
        SiteImportPlan plan = plan(siteId, pack);
        Site site = packageService.requireSite(siteId);
        String prefix = site.getPrefix();
        Set<String> settings = picked(selection.settings(), plan.settings().stream()
                .filter(row -> row.action().selectable()).map(SettingRow::key).toList());
        Set<String> categories = picked(selection.categories(), plan.categories().stream()
                .filter(row -> row.action().selectable()).map(CategoryRow::code).toList());
        Set<String> templateFiles = picked(selection.templates(), selectableFiles(plan.templates()));
        Set<String> themeFiles = picked(selection.themeFiles(), selectableFiles(plan.themeFiles()));
        Set<String> uploads = picked(selection.uploads(), selectableFiles(plan.uploads()));
        Set<String> contents = picked(selection.contents(), plan.contents().stream().map(ContentRow::code).toList());
        if (selection.links() && plan.links() == null) {
            throw new BusinessException(CHANGED);
        }
        checkSelection(pack, plan, categories, templateFiles, contents, prefix);
        try {
            for (String file : templateFiles) {
                templateService.save(prefix + "/" + file, pack.getTemplates().get(file));
            }
            for (String file : themeFiles) {
                staticStore.write(prefix, file, pack.getThemeFiles().get(file));
            }
            for (String file : uploads) {
                staticStore.write(prefix, file, pack.getUploadFiles().get(file));
            }
            registerUploads(pack, uploads, prefix);
            saveCategories(siteId, pack, plan, categories);
            replaceContents(siteId, pack, contents, prefix);
            if (selection.links()) {
                replaceLinks(pack, prefix);
            }
            applySettings(site, pack.getSite(), settings);
        } finally {
            freemarker.clearTemplateCache();
        }
        return new Result(settings.size(), categories.size(), templateFiles.size() + themeFiles.size() + uploads.size(),
                contents.size(), selection.links());
    }

    private List<SettingRow> settingRows(Site site, SitePackage.SiteSettings settings) {
        List<SettingRow> rows = new ArrayList<>();
        if (settings == null) {
            return rows;
        }
        // 站点名称不能空，包里没写就不列
        if (TextInput.trimToNull(settings.getName()) != null) {
            rows.add(settingRow("name", "站点名称", site.getName(), settings.getName()));
        }
        rows.add(settingRow("title", "网页标题", site.getTitle(), settings.getTitle()));
        rows.add(settingRow("keywords", "搜索关键词", site.getKeywords(), settings.getKeywords()));
        rows.add(settingRow("description", "站点简介", site.getDescription(), settings.getDescription()));
        return rows;
    }

    private SettingRow settingRow(String key, String label, String siteValue, String packageValue) {
        String left = TextInput.trimToNull(siteValue);
        String right = TextInput.trimToNull(packageValue);
        return new SettingRow(key, label, left, right, Objects.equals(left, right) ? Action.SAME : Action.DIFFERENT);
    }

    private List<CategoryRow> categoryRows(int siteId, SitePackage pack) {
        Map<String, Category> existing = new LinkedHashMap<>();
        for (Category category : categoryService.list(siteId)) {
            existing.put(category.getCode(), category);
        }
        List<CategoryRow> rows = new ArrayList<>();
        for (SitePackage.CategoryEntry entry : pack.getCategories()) {
            String code = entry.getCode().trim();
            String parentCode = emptyToNull(entry.getParentCode());
            Category same = existing.remove(code);
            Action action;
            if (same == null) {
                action = Action.NEW;
            } else if (!entry.getTypeCode().equals(same.getTypeCode())
                    || !Objects.equals(parentCode, same.getParentCode())) {
                action = Action.TYPE_MISMATCH;
            } else {
                action = sameSettings(entry, same) ? Action.SAME : Action.DIFFERENT;
            }
            rows.add(new CategoryRow(code, parentCode, entry.getName(), typeLabel(entry.getTypeCode()),
                    boundNames(entry), action, same == null ? null : same.getName()));
        }
        for (Category category : existing.values()) {
            rows.add(new CategoryRow(category.getCode(), category.getParentCode(), category.getName(),
                    typeLabel(category.getTypeCode()), boundNames(categoryEntries.entryOf(category)),
                    Action.SITE_ONLY, category.getName()));
        }
        return rows;
    }

    /** 栏目设置是不是和包里的一样：名称、网页标题、关键词、简介、排序、显不显示、每页条数、用的模板 */
    private boolean sameSettings(SitePackage.CategoryEntry entry, Category category) {
        Category incoming = categoryEntries.categoryOf(category.getSiteId(), entry);
        boolean singlePage = builtInTypes.isSinglePage(category.getTypeCode());
        return Objects.equals(TextInput.trimToNull(incoming.getName()), TextInput.trimToNull(category.getName()))
                && Objects.equals(TextInput.trimToNull(incoming.getTitle()), category.getTitle())
                && Objects.equals(TextInput.trimToNull(incoming.getKeywords()), category.getKeywords())
                && Objects.equals(TextInput.trimToNull(incoming.getDescription()), category.getDescription())
                && incoming.getSort() == category.getSort()
                && incoming.isVisible() == category.isVisible()
                && incoming.getPageSize() == category.getPageSize()
                && Objects.equals(incoming.getSourceCode(), builtInTypes.isSpecial(category.getTypeCode())
                        ? category.getSourceCode() : null)
                && Objects.equals(incoming.getListTemplate(), category.getListTemplate())
                && (singlePage || Objects.equals(incoming.getDetailTemplate(), category.getDetailTemplate()));
    }

    private List<FileRow> templateRows(String prefix, SitePackage pack) {
        List<FileRow> rows = new ArrayList<>();
        for (Map.Entry<String, String> template : pack.getTemplates().entrySet()) {
            String path = prefix + "/" + template.getKey();
            Action action = !templateStore.exists(path) ? Action.NEW
                    : normalize(templateStore.read(path)).equals(normalize(template.getValue())) ? Action.SAME
                            : Action.DIFFERENT;
            rows.add(new FileRow(template.getKey(), action));
        }
        for (String name : templateStore.fileNames(prefix)) {
            if (packageZip.acceptsTemplate(name) && !pack.getTemplates().containsKey(name)) {
                rows.add(new FileRow(name, Action.SITE_ONLY));
            }
        }
        return rows;
    }

    /** 样式文件、上传的文件按文件名比内容；样式文件把站点里有、包里没有的也列出来 */
    private List<FileRow> staticRows(String prefix, Map<String, byte[]> files, String folder, boolean listSiteOnly) {
        List<FileRow> rows = new ArrayList<>();
        for (Map.Entry<String, byte[]> file : files.entrySet()) {
            byte[] current = staticStore.read(prefix, file.getKey());
            Action action = current == null ? Action.NEW
                    : Arrays.equals(current, file.getValue()) ? Action.SAME : Action.DIFFERENT;
            rows.add(new FileRow(file.getKey(), action));
        }
        if (listSiteOnly) {
            for (String file : staticStore.listFiles(prefix, folder)) {
                if (!files.containsKey(file)) {
                    rows.add(new FileRow(file, Action.SITE_ONLY));
                }
            }
        }
        return rows;
    }

    /** 包里有内容的栏目（类型对不上、导不进来的栏目不列） */
    private List<ContentRow> contentRows(int siteId, SitePackage pack, List<CategoryRow> categoryRows) {
        Map<String, Category> existing = byCode(siteId);
        List<ContentRow> rows = new ArrayList<>();
        for (int i = 0; i < pack.getCategories().size(); i++) {
            SitePackage.CategoryEntry entry = pack.getCategories().get(i);
            List<Map<String, String>> packageRows = pack.getContents().getOrDefault(entry.getCode(), List.of());
            if (packageRows.isEmpty() || categoryRows.get(i).action() == Action.TYPE_MISMATCH) {
                continue;
            }
            Category category = existing.get(categoryRows.get(i).code());
            int siteCount = category == null ? 0 : siteData.countCategory(category.getTableName(), category.getId());
            rows.add(new ContentRow(categoryRows.get(i).code(), entry.getName(), siteCount, packageRows.size()));
        }
        return rows;
    }

    private LinksRow linksRow(String prefix, SitePackage pack) {
        List<Map<String, String>> links = pack.getData().getOrDefault(SitePackage.LINKS, List.of());
        if (links.isEmpty()) {
            return null;
        }
        return new LinksRow(siteData.count(SiteTableSql.linkTable(prefix)), links.size());
    }

    /** 包里的栏目要用的模板：种类、类型要对得上，包里或者站点里得有 */
    private void checkBound(SitePackage.CategoryEntry entry, SitePackage pack, String prefix) {
        for (String file : boundFiles(entry)) {
            if (!pack.getTemplates().containsKey(file) && !templateStore.exists(prefix + "/" + file)) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」用的模板 " + file + " 包里没有，站点里也没有");
            }
        }
    }

    /** 栏目要用的模板文件，顺带查种类、类型对不对得上 */
    private List<String> boundFiles(SitePackage.CategoryEntry entry) {
        Category probe = new Category();
        probe.setName(entry.getName());
        probe.setTypeCode(entry.getTypeCode());
        List<String> files = new ArrayList<>();
        for (String slot : List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL)) {
            String file = emptyToNull(SiteTemplateStore.LIST.equals(slot) ? entry.getListTemplate()
                    : entry.getDetailTemplate());
            if (file == null || !templates.hasSlot(probe, slot)) {
                continue;
            }
            if (!templates.fits(probe, slot, file)) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」用的模板 " + file + " 和栏目类型对不上");
            }
            files.add(file);
        }
        return files;
    }

    /** 勾选的组合能不能导：栏目用的模板、下级栏目的上级、内容所在的栏目，导完都得在站点里 */
    private void checkSelection(SitePackage pack, SiteImportPlan plan, Set<String> categories,
            Set<String> templateFiles, Set<String> contents, String prefix) {
        Map<String, Action> actions = new HashMap<>();
        plan.categories().forEach(row -> actions.put(row.code(), row.action()));
        for (SitePackage.CategoryEntry entry : pack.getCategories()) {
            String code = entry.getCode().trim();
            if (categories.contains(code)) {
                for (String file : boundFiles(entry)) {
                    if (!templateFiles.contains(file) && !templateStore.exists(prefix + "/" + file)) {
                        throw new BusinessException("栏目「" + entry.getName() + "」用的模板 " + file
                                + " 站点里没有，要一起勾上");
                    }
                }
                String parentCode = emptyToNull(entry.getParentCode());
                if (actions.get(code) == Action.NEW && parentCode != null) {
                    Action parent = actions.get(parentCode);
                    if (parent == Action.TYPE_MISMATCH || parent == Action.NEW && !categories.contains(parentCode)) {
                        throw new BusinessException("栏目「" + entry.getName() + "」的上级栏目（" + parentCode
                                + "）导不进来，要先勾上上级栏目");
                    }
                }
                String sourceCode = emptyToNull(entry.getSourceCode());
                if (sourceCode != null) {
                    Action source = actions.get(sourceCode);
                    if (source == Action.TYPE_MISMATCH || source == Action.NEW && !categories.contains(sourceCode)) {
                        throw new BusinessException("专题栏目「" + entry.getName() + "」调用的栏目（" + sourceCode
                                + "）导不进来，要先勾上它");
                    }
                }
            }
            if (contents.contains(code) && actions.get(code) == Action.NEW && !categories.contains(code)) {
                throw new BusinessException("栏目「" + entry.getName() + "」没勾，它的内容导不进来");
            }
        }
    }

    /** 新放进去的上传文件登记到附件表（站点里已经登记过的不重复登记） */
    private void registerUploads(SitePackage pack, Set<String> uploads, String prefix) {
        if (uploads.isEmpty()) {
            return;
        }
        String table = SiteTableSql.fileTable(prefix);
        Set<String> registered = new HashSet<>();
        siteData.read(table).forEach(row -> registered.add(row.get("path")));
        List<Map<String, String>> rows = new ArrayList<>();
        for (Map<String, String> row : pack.getData().getOrDefault(SitePackage.FILES, List.of())) {
            String path = row.get("path");
            if (path != null && uploads.contains(path.replaceFirst("^/", "")) && registered.add(path)) {
                Map<String, String> copy = new LinkedHashMap<>(row);
                copy.remove("id");
                copy.remove("site_id");
                rows.add(copy);
            }
        }
        siteData.insert(table, rows);
    }

    /** 新建或更新勾选的栏目，先大栏目再下级栏目 */
    private void saveCategories(int siteId, SitePackage pack, SiteImportPlan plan, Set<String> codes) {
        Map<String, Action> actions = new HashMap<>();
        plan.categories().forEach(row -> actions.put(row.code(), row.action()));
        for (int stage = 0; stage < CategoryEntries.STAGES; stage++) {
            for (SitePackage.CategoryEntry entry : pack.getCategories()) {
                String code = entry.getCode().trim();
                String parentCode = emptyToNull(entry.getParentCode());
                if (categoryEntries.stageOf(entry) != stage || !codes.contains(code)) {
                    continue;
                }
                Category category = categoryEntries.categoryOf(siteId, entry);
                if (actions.get(code) == Action.NEW) {
                    if (parentCode != null) {
                        category.setParentId(requireByCode(siteId, parentCode).getId());
                    }
                    typeService.createCategory(category, entry.getTypeCode());
                } else {
                    category.setId(requireByCode(siteId, code).getId());
                    categoryService.save(category);
                }
            }
        }
    }

    /**
     * 勾选的栏目内容整块替换：删掉站点里这个栏目的内容和它们的标签关系、图片使用记录，插进包里的。
     * 内容编号由数据库新给，包里标签关系、图片使用记录里的内容编号跟着换；标签按名称对上站点里的，没有就新建
     */
    private void replaceContents(int siteId, SitePackage pack, Set<String> codes, String prefix) {
        if (codes.isEmpty()) {
            return;
        }
        String tagTable = SiteTableSql.tagTable(prefix);
        String relationTable = SiteTableSql.tagRelationTable(prefix);
        String usageTable = SiteTableSql.fileUsageTable(prefix);
        Map<String, String> packageTags = new HashMap<>();
        for (Map<String, String> row : pack.getData().getOrDefault(SitePackage.TAGS, List.of())) {
            packageTags.put(row.get("id"), row.get("name"));
        }
        Map<String, Long> siteTags = new HashMap<>();
        for (Map<String, String> row : siteData.read(tagTable)) {
            siteTags.put(row.get("name"), Long.parseLong(row.get("id")));
        }
        Map<String, Category> existing = byCode(siteId);
        for (SitePackage.CategoryEntry entry : pack.getCategories()) {
            String code = entry.getCode().trim();
            if (!codes.contains(code)) {
                continue;
            }
            Category category = existing.get(code);
            if (category == null) {
                throw new BusinessException(CHANGED);
            }
            siteData.deleteCategory(category.getTableName(), category.getId());
            siteData.deleteCategory(relationTable, category.getId());
            siteData.deleteCategory(usageTable, category.getId());
            Map<String, Long> newIds = new HashMap<>();
            for (Map<String, String> row : pack.getContents().getOrDefault(entry.getCode(), List.of())) {
                Map<String, String> copy = new LinkedHashMap<>(row);
                String oldId = copy.remove("id");
                copy.put("category_id", String.valueOf(category.getId()));
                newIds.put(oldId, siteData.insertReturningId(category.getTableName(), copy));
            }
            String packageCategoryId = String.valueOf(entry.getId());
            List<Map<String, String>> relations = new ArrayList<>();
            for (Map<String, String> row : rowsOf(pack, SitePackage.CONTENT_TAG, packageCategoryId)) {
                String name = packageTags.get(row.get("tag_id"));
                if (name == null) {
                    throw new BusinessException("包里的标签关系指向一个不存在的标签（编号 " + row.get("tag_id") + "）");
                }
                Long tagId = siteTags.get(name);
                if (tagId == null) {
                    tagId = siteData.insertReturningId(tagTable, Map.of("name", name));
                    siteTags.put(name, tagId);
                }
                relations.add(Map.of("tag_id", String.valueOf(tagId), "category_id",
                        String.valueOf(category.getId()), "content_id", newId(newIds, row)));
            }
            siteData.insert(relationTable, relations);
            List<Map<String, String>> usage = new ArrayList<>();
            for (Map<String, String> row : rowsOf(pack, SitePackage.FILE_USAGE, packageCategoryId)) {
                usage.add(Map.of("category_id", String.valueOf(category.getId()), "content_id", newId(newIds, row),
                        "path", row.get("path")));
            }
            siteData.insert(usageTable, usage);
        }
    }

    private void replaceLinks(SitePackage pack, String prefix) {
        String table = SiteTableSql.linkTable(prefix);
        siteData.deleteAll(table);
        List<Map<String, String>> rows = new ArrayList<>();
        for (Map<String, String> row : pack.getData().getOrDefault(SitePackage.LINKS, List.of())) {
            Map<String, String> copy = new LinkedHashMap<>(row);
            copy.remove("id");
            rows.add(copy);
        }
        siteData.insert(table, rows);
    }

    private void applySettings(Site site, SitePackage.SiteSettings settings, Set<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        if (keys.contains("name")) {
            site.setName(settings.getName());
        }
        if (keys.contains("title")) {
            site.setTitle(settings.getTitle());
        }
        if (keys.contains("keywords")) {
            site.setKeywords(settings.getKeywords());
        }
        if (keys.contains("description")) {
            site.setDescription(settings.getDescription());
        }
        siteService.save(site);
    }

    /** 包里某张零散表里属于某个栏目（包里的栏目编号）的行 */
    private List<Map<String, String>> rowsOf(SitePackage pack, String key, String packageCategoryId) {
        return pack.getData().getOrDefault(key, List.of()).stream()
                .filter(row -> packageCategoryId.equals(row.get("category_id"))).toList();
    }

    private String newId(Map<String, Long> newIds, Map<String, String> row) {
        Long id = newIds.get(row.get("content_id"));
        if (id == null) {
            throw new BusinessException("包里的数据指向一条不存在的内容（编号 " + row.get("content_id") + "）");
        }
        return String.valueOf(id);
    }

    /** 勾选的都得在能导的清单里，不在就是清单变了 */
    private Set<String> picked(List<String> selected, List<String> selectable) {
        Set<String> result = new java.util.LinkedHashSet<>();
        for (String item : selected == null ? List.<String>of() : selected) {
            if (!selectable.contains(item)) {
                throw new BusinessException(CHANGED);
            }
            result.add(item);
        }
        return result;
    }

    private List<String> selectableFiles(List<FileRow> rows) {
        return rows.stream().filter(row -> row.action().selectable()).map(FileRow::file).toList();
    }

    private Map<String, Category> byCode(int siteId) {
        Map<String, Category> map = new HashMap<>();
        for (Category category : categoryService.list(siteId)) {
            map.put(category.getCode(), category);
        }
        return map;
    }

    private Category requireByCode(int siteId, String code) {
        Category category = byCode(siteId).get(code);
        if (category == null) {
            throw new BusinessException("栏目 " + code + " 不存在");
        }
        return category;
    }

    private String typeLabel(String typeCode) {
        if (builtInTypes.isSinglePage(typeCode)) {
            return "单页";
        }
        String name = typeService.typeName(typeCode);
        return name == null ? typeCode : name;
    }

    private String boundNames(SitePackage.CategoryEntry entry) {
        List<String> names = new ArrayList<>();
        if (emptyToNull(entry.getListTemplate()) != null) {
            names.add(entry.getListTemplate());
        }
        if (emptyToNull(entry.getDetailTemplate()) != null && !builtInTypes.isSinglePage(entry.getTypeCode())) {
            names.add(entry.getDetailTemplate());
        }
        return String.join("、", names);
    }

    /** 比对模板时不管换行是"回车+换行"还是"换行" */
    private String normalize(String text) {
        return text.replace("\r\n", "\n");
    }

    private static String emptyToNull(String text) {
        return text == null || text.isEmpty() ? null : text;
    }
}
