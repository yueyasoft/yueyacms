package com.kaifa.cms.categorypack;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.categorypack.CategoryImportPlan.CategoryAction;
import com.kaifa.cms.categorypack.CategoryImportPlan.CategoryRow;
import com.kaifa.cms.categorypack.CategoryImportPlan.FileAction;
import com.kaifa.cms.categorypack.CategoryImportPlan.FileRow;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.category.CategoryTemplates;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.content.type.CategoryTypeDefinition;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.front.ThemeFiles;
import com.kaifa.cms.sitepack.CategoryEntries;
import com.kaifa.cms.sitepack.SitePackage;
import com.kaifa.cms.template.SharedTemplateService;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.SiteTemplateStore.CategoryTemplate;
import com.kaifa.cms.template.TemplateService;

/**
 * 栏目的导入导出：开发时把做好的栏目（带它用的模板、勾选的样式文件）从一个站点搬到另一个站点，不带内容。
 * 导入时按英文代号比对栏目、按文件名比对模板和样式文件：
 * 站点里没有的新建；一模一样的不动直接用；不一样的默认保留站点里的，人勾了"覆盖"才换成包里的。
 * 同代号但类型或上级不同的栏目不导入。站点里别的栏目、内容、公用模板都不动。
 * 下级栏目带着上级栏目的英文代号：上级要么在包里，要么站点里已经有，没有就整个包不导。
 */
@Service
public class CategoryPackageService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final CategoryService categoryService;
    private final CategoryTypeService typeService;
    private final BuiltInCategoryTypes builtInTypes;
    private final CategoryTemplates templates;
    private final SiteTemplateStore templateStore;
    private final TemplateService templateService;
    private final SharedTemplateService sharedTemplates;
    private final StaticStore staticStore;
    private final CategoryPackageZip packageZip;
    private final CategoryEntries categoryEntries;

    public CategoryPackageService(CategoryService categoryService, CategoryTypeService typeService,
            BuiltInCategoryTypes builtInTypes, CategoryTemplates templates, SiteTemplateStore templateStore,
            TemplateService templateService, SharedTemplateService sharedTemplates, StaticStore staticStore,
            CategoryPackageZip packageZip, CategoryEntries categoryEntries) {
        this.categoryEntries = categoryEntries;
        this.categoryService = categoryService;
        this.typeService = typeService;
        this.builtInTypes = builtInTypes;
        this.templates = templates;
        this.templateStore = templateStore;
        this.templateService = templateService;
        this.sharedTemplates = sharedTemplates;
        this.staticStore = staticStore;
        this.packageZip = packageZip;
    }

    /** 导入的结果。hidden 是导入后设成不显示的栏目，网站上原来生成好的页面要删掉 */
    public record Result(int created, int updated, int skipped, int filesWritten, List<String> errors,
            List<Category> hidden) {
    }

    /** 导出时能勾选的样式文件：站点样式文件夹里的全部文件，例如 theme/docs.css */
    public List<String> themeFiles(int siteId) {
        String prefix = sharedTemplates.prefix(siteId);
        return staticStore.listFiles(prefix, ThemeFiles.FOLDER).stream().filter(ThemeFiles::accepts).sorted().toList();
    }

    /** 下载时的文件名 */
    public String fileName(int siteId) {
        return "categories-" + sharedTemplates.prefix(siteId) + "-" + LocalDateTime.now().format(FILE_TIME) + ".zip";
    }

    /** 把选中的栏目（带它们用的模板）和勾选的样式文件打成一个 zip，放在临时文件里，返回位置 */
    public Path export(int siteId, List<Integer> categoryIds, List<String> themeFiles) {
        Set<Integer> ids = new HashSet<>(categoryIds == null ? List.of() : categoryIds);
        if (ids.isEmpty()) {
            throw new BusinessException("请至少勾选一个栏目");
        }
        String prefix = sharedTemplates.prefix(siteId);
        CategoryPackage pack = new CategoryPackage();
        for (Category category : categoryService.list(siteId)) {
            if (!ids.contains(category.getId())) {
                continue;
            }
            for (String slot : List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL)) {
                // 顺便把以前建的栏目的老模板文件落实成新名字，文件不在了照默认模板补一份
                String file = categoryService.templateFile(category, slot);
                if (file != null) {
                    pack.getTemplates().put(file.substring(prefix.length() + 1), templateStore.read(file));
                }
            }
            pack.getCategories().add(categoryEntries.entryOf(category));
        }
        if (pack.getCategories().isEmpty()) {
            throw new BusinessException("勾选的栏目不存在，可能已被删除，请刷新页面");
        }
        Set<String> allowed = new HashSet<>(themeFiles(siteId));
        for (String file : themeFiles == null ? List.<String>of() : themeFiles) {
            if (!allowed.contains(file)) {
                throw new BusinessException("样式文件 " + file + " 不存在，可能已被删除，请刷新页面");
            }
            pack.getThemeFiles().put(file, staticStore.read(prefix, file));
        }
        try {
            Path zip = Files.createTempFile("cms-category-export-", ".zip");
            packageZip.write(pack, zip);
            return zip;
        } catch (IOException e) {
            throw new UncheckedIOException("生成导出文件失败", e);
        }
    }

    /** 读一个上传的栏目包 */
    public CategoryPackage read(Path zip) {
        return packageZip.read(zip);
    }

    /**
     * 看看包导进这个站点会怎么处理，什么都不写。包本身有问题（模板写法有错、栏目用的模板对不上类型、
     * 用的模板包里没有站点里也没有……）直接报错，一个都不导
     */
    public CategoryImportPlan plan(int siteId, CategoryPackage pack) {
        String prefix = sharedTemplates.prefix(siteId);
        checkTemplates(pack);
        List<Category> existing = categoryService.list(siteId);
        List<CategoryRow> categoryRows = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        for (SitePackage.CategoryEntry entry : pack.getCategories()) {
            String code = entry.getCode() == null ? "" : entry.getCode().trim();
            if (!codes.add(code)) {
                throw new BusinessException("包里有两个英文代号都是 " + code + " 的栏目");
            }
            CategoryTypeDefinition type = builtInTypes.find(entry.getTypeCode() == null ? "" : entry.getTypeCode());
            if (type == null) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」的类型（" + entry.getTypeCode()
                        + "）这里没有");
            }
            checkBoundTemplates(entry, pack, prefix);
            String parentCode = emptyToNull(entry.getParentCode());
            if (parentCode != null) {
                checkParent(entry, parentCode, pack, existing);
            }
            Category same = existing.stream().filter(c -> c.getCode().equals(code)).findFirst().orElse(null);
            boolean sameKind = same != null && type.getCode().equals(same.getTypeCode())
                    && java.util.Objects.equals(parentCode, same.getParentCode());
            CategoryAction action = same == null ? CategoryAction.CREATE
                    : sameKind ? CategoryAction.EXISTS : CategoryAction.TYPE_MISMATCH;
            String typeName = builtInTypes.isSinglePage(type.getCode()) ? "单页" : type.getName();
            categoryRows.add(new CategoryRow(code, parentCode, entry.getName(), typeName, boundNames(entry), action,
                    same == null ? null : same.getName()));
        }
        Set<String> unused = unusedTemplates(pack, categoryRows);
        List<FileRow> fileRows = new ArrayList<>();
        for (var template : pack.getTemplates().entrySet()) {
            String file = template.getKey();
            String path = prefix + "/" + file;
            FileAction action = unused.contains(file) ? FileAction.UNUSED : fileAction(templateStore.exists(path),
                    () -> normalize(templateStore.read(path)).equals(normalize(template.getValue())));
            String usedBy = action == FileAction.CONFLICT ? templates.names(templates.usedBy(siteId, file)) : null;
            CategoryTemplate parsed = templateStore.parseCategoryTemplate(file);
            fileRows.add(new FileRow(file, kindLabel(parsed), action, usedBy));
        }
        for (var theme : pack.getThemeFiles().entrySet()) {
            String file = theme.getKey();
            boolean exists = staticStore.find(prefix, file) != null;
            FileAction action = fileAction(exists,
                    () -> Arrays.equals(staticStore.read(prefix, file), theme.getValue()));
            fileRows.add(new FileRow(file, "样式文件", action, null));
        }
        return new CategoryImportPlan(categoryRows, fileRows);
    }

    /**
     * 照清单导入。overwriteCodes 是勾了"覆盖"的同代号栏目，overwriteFiles 是勾了"覆盖"的文件。
     * 先放文件再建栏目：栏目要绑的模板得先在。某个栏目建不成（比如数据表名太长）不影响别的栏目，原因记在结果里
     */
    public Result apply(int siteId, CategoryPackage pack, Set<String> overwriteCodes, Set<String> overwriteFiles) {
        CategoryImportPlan plan = plan(siteId, pack);
        String prefix = sharedTemplates.prefix(siteId);
        int filesWritten = 0;
        for (FileRow row : plan.files()) {
            boolean write = row.action() == FileAction.NEW
                    || row.action() == FileAction.CONFLICT && overwriteFiles.contains(row.file());
            if (!write) {
                continue;
            }
            if (pack.getTemplates().containsKey(row.file())) {
                templateService.save(prefix + "/" + row.file(), pack.getTemplates().get(row.file()));
            } else {
                staticStore.write(prefix, row.file(), pack.getThemeFiles().get(row.file()));
            }
            filesWritten++;
        }
        int created = 0;
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();
        List<String> hiddenCodes = new ArrayList<>();
        // 先导大栏目再导下级栏目：下级栏目要挂到上级下面，上级得先在
        for (boolean children : List.of(false, true)) {
            for (int i = 0; i < plan.categories().size(); i++) {
                CategoryRow row = plan.categories().get(i);
                if ((row.parentCode() != null) != children) {
                    continue;
                }
                SitePackage.CategoryEntry entry = pack.getCategories().get(i);
                boolean overwrite = row.action() == CategoryAction.EXISTS && overwriteCodes.contains(row.code());
                if (row.action() == CategoryAction.TYPE_MISMATCH
                        || row.action() == CategoryAction.EXISTS && !overwrite) {
                    skipped++;
                    continue;
                }
                try {
                    Category category = categoryEntries.categoryOf(siteId, entry);
                    if (row.action() == CategoryAction.CREATE) {
                        if (row.parentCode() != null) {
                            category.setParentId(findByCode(siteId, row.parentCode()).getId());
                        }
                        typeService.createCategory(category, entry.getTypeCode());
                        created++;
                    } else {
                        category.setId(findByCode(siteId, row.code()).getId());
                        categoryService.save(category);
                        updated++;
                    }
                    if (!entry.isVisible()) {
                        hiddenCodes.add(row.code());
                    }
                } catch (BusinessException e) {
                    errors.add("栏目「" + row.name() + "」没导入：" + e.getMessage());
                }
            }
        }
        List<Category> hidden = categoryService.list(siteId).stream()
                .filter(category -> hiddenCodes.contains(category.getCode())).toList();
        return new Result(created, updated, skipped, filesWritten, errors, hidden);
    }

    /** 只有不导入的栏目（类型对不上的）在用的模板：这些不放进站点，免得多出没人用的模板 */
    private Set<String> unusedTemplates(CategoryPackage pack, List<CategoryRow> rows) {
        Set<String> used = new HashSet<>();
        Set<String> skipped = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            SitePackage.CategoryEntry entry = pack.getCategories().get(i);
            Set<String> target = rows.get(i).action() == CategoryAction.TYPE_MISMATCH ? skipped : used;
            target.add(entry.getListTemplate());
            target.add(entry.getDetailTemplate());
        }
        skipped.removeAll(used);
        return skipped;
    }

    /**
     * 下级栏目的上级：包里有（得是大栏目、类型一样），或者站点里已经有（得是大栏目、类型一样、不是单页）。
     * 都没有就整个包不导
     */
    private void checkParent(SitePackage.CategoryEntry entry, String parentCode, CategoryPackage pack,
            List<Category> existing) {
        String label = "包里的栏目「" + entry.getName() + "」";
        SitePackage.CategoryEntry inPack = pack.getCategories().stream()
                .filter(item -> parentCode.equals(item.getCode())).findFirst().orElse(null);
        Category inSite = existing.stream().filter(item -> parentCode.equals(item.getCode())).findFirst()
                .orElse(null);
        String parentType = inPack != null ? inPack.getTypeCode() : inSite == null ? null : inSite.getTypeCode();
        boolean parentIsTop = inPack != null ? emptyToNull(inPack.getParentCode()) == null
                : inSite != null && !inSite.isChild();
        if (parentType == null) {
            throw new BusinessException(label + "的上级栏目（" + parentCode + "）包里没有，这个站点里也没有，"
                    + "请把上级栏目一起导出，或者先在这个站点建好它");
        }
        if (!parentIsTop || builtInTypes.isSinglePage(parentType)) {
            throw new BusinessException(label + "的上级栏目（" + parentCode + "）不是能带下级栏目的大栏目");
        }
        if (!builtInTypes.isSinglePage(entry.getTypeCode()) && !parentType.equals(entry.getTypeCode())) {
            throw new BusinessException(label + "和它的上级栏目（" + parentCode + "）类型不一样");
        }
    }

    /** 包里的模板都得是栏目模板（公用模板不在栏目包里），而且写法没错 */
    private void checkTemplates(CategoryPackage pack) {
        for (var template : pack.getTemplates().entrySet()) {
            if (templateStore.parseCategoryTemplate(template.getKey()) == null) {
                throw new BusinessException("包里的 " + template.getKey() + " 不是栏目模板，栏目包里只能有列表模板、单页模板、内容模板");
            }
            try {
                templateService.check(template.getValue());
            } catch (BusinessException e) {
                throw new BusinessException("包里的模板 " + template.getKey() + " 有错：" + e.getMessage());
            }
        }
    }

    /** 栏目要用的模板：种类、类型要对得上，包里或者站点里得有 */
    private void checkBoundTemplates(SitePackage.CategoryEntry entry, CategoryPackage pack, String prefix) {
        Category probe = new Category();
        probe.setTypeCode(entry.getTypeCode());
        for (String slot : List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL)) {
            String file = SiteTemplateStore.LIST.equals(slot) ? entry.getListTemplate() : entry.getDetailTemplate();
            if (file == null || file.isEmpty() || !templates.hasSlot(probe, slot)) {
                continue;
            }
            CategoryTemplate parsed = templateStore.parseCategoryTemplate(file);
            boolean matches = parsed != null && parsed.kind().equals(templates.kindOf(probe, slot))
                    && (!SiteTemplateStore.DETAIL.equals(slot) || parsed.typeCode().equals(templates.typeOf(probe)));
            if (!matches) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」用的模板 " + file + " 和栏目类型对不上");
            }
            if (!pack.getTemplates().containsKey(file) && !templateStore.exists(prefix + "/" + file)) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」用的模板 " + file
                        + " 包里没有，这个站点里也没有");
            }
        }
    }

    private FileAction fileAction(boolean exists, java.util.function.BooleanSupplier same) {
        if (!exists) {
            return FileAction.NEW;
        }
        return same.getAsBoolean() ? FileAction.SAME : FileAction.CONFLICT;
    }

    /** 比对模板时不管换行是"回车+换行"还是"换行"（后台保存时统一成换行） */
    private String normalize(String text) {
        return text.replace("\r\n", "\n");
    }

    private String kindLabel(CategoryTemplate template) {
        if (SiteTemplateStore.DETAIL.equals(template.kind())) {
            String typeName = typeService.typeName(template.typeCode());
            return "内容模板（" + (typeName == null ? template.typeCode() : typeName) + "）";
        }
        return SiteTemplateStore.PAGE.equals(template.kind()) ? "单页模板" : "列表模板";
    }

    private String boundNames(SitePackage.CategoryEntry entry) {
        Set<String> names = new LinkedHashSet<>();
        if (entry.getListTemplate() != null) {
            names.add(entry.getListTemplate());
        }
        if (entry.getDetailTemplate() != null && !builtInTypes.isSinglePage(entry.getTypeCode())) {
            names.add(entry.getDetailTemplate());
        }
        return String.join("、", names);
    }

    private Category findByCode(int siteId, String code) {
        return categoryService.list(siteId).stream().filter(c -> c.getCode().equals(code)).findFirst()
                .orElseThrow(() -> new BusinessException("栏目不存在，可能已被删除"));
    }



    private String emptyToNull(String text) {
        return text == null || text.isEmpty() ? null : text;
    }
}
