package com.kaifa.cms.sitepack;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.category.CategoryTemplates;
import com.kaifa.cms.content.field.SiteTableSql;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.content.file.UploadStorage;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.front.SiteAssets;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.front.ThemeFiles;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.TemplateService;

import freemarker.template.Configuration;

/**
 * 整站数据包的导出和导入。
 * 导出：把一个站点的设置、栏目、每个栏目的内容数据表、标签、附件记录、友情链接、上传的文件，
 * 连同全部模板和样式，装成一个包。
 * 导入：整站替换。先把包读一遍、查一遍，包有问题直接拒绝，站点一点不动；
 * 包没问题就把站点原有的全部内容删掉（栏目和它们的数据表、标签、附件、友情链接、模板、样式、上传的文件、
 * 生成好的页面），再照清单把栏目一个一个建好（数据表、字段跟着建好），把内容、标签这些数据插进去，
 * 最后放模板、样式和上传的文件。站点本身（编号、域名、证书、发布接口密钥）不动。
 * 删掉以后导入中途出错的话，站点会清成空的，不会留下一半新一半旧的数据。
 * 生成好的静态页面不在包里，导入后重新生成。
 */
@Service
public class SitePackageService {

    /** 站点静态文件夹里放样式的那个子文件夹 */
    private static final String THEME_FOLDER = ThemeFiles.FOLDER;
    /** 站点静态文件夹里放上传文件的子文件夹 */
    private static final String UPLOAD_FOLDER = "upload";

    private final SiteService siteService;
    private final CategoryService categoryService;
    private final CategoryTypeService typeService;
    private final SiteTemplateStore templateStore;
    private final StaticStore staticStore;
    private final SiteAssets siteAssets;
    private final SitePackageZip packageZip;
    private final SiteDataTable siteData;
    private final TableSchema schema;
    private final Configuration freemarker;
    private final CategoryTemplates templates;
    private final CategoryEntries categoryEntries;
    private final TemplateService templateService;

    public SitePackageService(SiteService siteService, CategoryService categoryService,
            CategoryTypeService typeService, SiteTemplateStore templateStore, StaticStore staticStore,
            SiteAssets siteAssets, SitePackageZip packageZip, SiteDataTable siteData, TableSchema schema,
            Configuration freemarker, CategoryTemplates templates, CategoryEntries categoryEntries,
            TemplateService templateService) {
        this.templates = templates;
        this.categoryEntries = categoryEntries;
        this.templateService = templateService;
        this.siteService = siteService;
        this.categoryService = categoryService;
        this.typeService = typeService;
        this.templateStore = templateStore;
        this.staticStore = staticStore;
        this.siteAssets = siteAssets;
        this.packageZip = packageZip;
        this.siteData = siteData;
        this.schema = schema;
        this.freemarker = freemarker;
    }

    /**
     * 把站点的全部数据写成一个 zip 文件，返回这个临时文件。用的人负责下载完以后把它删掉。
     * 内容数据是一张表一张表读、一边读一边写进压缩包的，不会把整站数据同时放进内存。
     */
    public Path exportSite(int siteId) {
        return exportSite(siteId, new ArrayList<>());
    }

    /**
     * 和 exportSite(siteId) 一样，另外把因为名字或格式不合规则、没能放进包里的文件（在站点静态文件夹里的位置）
     * 加进 skipped，导出默认站点时列给开发的人看
     */
    public Path exportSite(int siteId, List<String> skipped) {
        Site site = requireSite(siteId);
        String prefix = site.getPrefix();
        // 还没用到过的模板、样式文件这时可能还不存在，先让它们都在，导出的包才是全的
        siteService.templateFile(site, SiteTemplateStore.LAYOUT);
        siteAssets.ensure(prefix);
        SitePackage sitePackage = new SitePackage();
        sitePackage.getSite().setName(site.getName());
        sitePackage.getSite().setTitle(site.getTitle());
        sitePackage.getSite().setKeywords(site.getKeywords());
        sitePackage.getSite().setDescription(site.getDescription());
        Map<String, Category> categories = new LinkedHashMap<>();
        for (Category category : categoryService.list(siteId)) {
            if (typeService.typeName(category.getTypeCode()) == null) {
                throw new BusinessException("栏目「" + category.getName() + "」认不出是什么类型，导不出来");
            }
            // 先让栏目用的模板都落实到文件上（以前建的栏目这时把老文件改成新名字），清单里才记得上用的是哪个
            categoryService.templateFile(category, SiteTemplateStore.LIST);
            categoryService.templateFile(category, SiteTemplateStore.DETAIL);
            SitePackage.CategoryEntry entry = categoryEntries.entryOf(category);
            entry.setId(category.getId());
            sitePackage.getCategories().add(entry);
            categories.put(category.getCode(), category);
        }
        readTemplates(prefix, sitePackage);
        for (String file : staticStore.listFiles(prefix, THEME_FOLDER)) {
            byte[] data = packageZip.acceptsThemeFile(file) ? staticStore.read(prefix, file) : null;
            if (data != null) {
                sitePackage.getThemeFiles().put(file, data);
            } else {
                skipped.add(file);
            }
        }
        for (String file : staticStore.listFiles(prefix, UPLOAD_FOLDER)) {
            byte[] data = UploadStorage.isStoredFile(file) ? staticStore.read(prefix, file) : null;
            if (data != null) {
                sitePackage.getUploadFiles().put(file, data);
            } else {
                skipped.add(file);
            }
        }
        try {
            Path target = Files.createTempFile("cms-site-package-", ".zip");
            try {
                packageZip.write(sitePackage, target,
                        code -> siteData.readCategory(categories.get(code).getTableName(),
                                categories.get(code).getId()),
                        key -> dataRows(key, prefix));
            } catch (RuntimeException e) {
                Files.deleteIfExists(target);
                throw e;
            }
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("生成导出文件失败", e);
        }
    }

    /**
     * 把一个包导进站点，站点原有的内容全部换成包里的，返回建了几个栏目。
     * zipFile 是上传的 zip 文件存成的临时文件。
     */
    public int importSite(int siteId, Path zipFile) {
        Site site = requireSite(siteId);
        // 先把包整个读完、查完，有问题在这里就停下，站点原有的内容还在
        SitePackage sitePackage = packageZip.read(zipFile);
        checkCategories(sitePackage);
        checkTemplates(sitePackage);
        clearSite(site);
        try {
            fill(site, sitePackage);
            return sitePackage.getCategories().size();
        } catch (RuntimeException e) {
            try {
                clearSite(site);
            } catch (RuntimeException ignored) {
                // 清理时出错也不能盖住原来的错误
            }
            String reason = e instanceof BusinessException ? e.getMessage() : "程序出错，详情见运行记录";
            BusinessException failed = new BusinessException(
                    "导入到一半出错了。站点原有的内容已经删掉，现在是一个空站点，可以换一个包再导入。原因：" + reason);
            failed.initCause(e);
            throw failed;
        } finally {
            // 页面引擎会把读过的模板记在内存里，换了文件要让它忘掉
            freemarker.clearTemplateCache();
        }
    }

    /**
     * 程序自带的默认站点第一次安装：站点是空的，把包里的栏目、内容这些数据写进数据库（栏目的数据表照常由建栏目时建），
     * 模板、样式、上传的文件放回站点的文件夹，和整站导入用的是同一套步骤。
     * 以前导出的默认站点只有数据、没有模板，那时模板是跟着程序文件夹拷过去的，这种就照旧从站点的模板文件夹里读
     */
    public void install(Site site, SitePackage sitePackage) {
        if (sitePackage.getTemplates().isEmpty()) {
            readTemplates(site.getPrefix(), sitePackage);
        }
        checkCategories(sitePackage);
        checkTemplates(sitePackage);
        try {
            fill(site, sitePackage);
        } finally {
            freemarker.clearTemplateCache();
        }
    }

    /** 包里的数据写进空站点：建栏目、写内容和零散的表、放文件、绑模板、站点设置 */
    private void fill(Site site, SitePackage sitePackage) {
        Map<Integer, Category> categories = createCategories(site.getId(), sitePackage);
        importContents(sitePackage, categories);
        importData(sitePackage, site.getPrefix(), categories);
        importFiles(site, sitePackage);
        bindTemplates(site, sitePackage, categories);
        applySiteSettings(site, sitePackage.getSite());
    }

    /** 站点模板文件夹里的模板都放进包里 */
    private void readTemplates(String prefix, SitePackage sitePackage) {
        for (String name : templateStore.fileNames(prefix)) {
            if (packageZip.acceptsTemplate(name)) {
                sitePackage.getTemplates().put(name, templateStore.read(prefix + "/" + name));
            }
        }
    }

    /** 导出的文件叫什么名字：域名-site-package.zip */
    public String fileName(int siteId) {
        return requireSite(siteId).getDomain() + "-site-package.zip";
    }

    /** 导出时按零散表的代号去读对应的表 */
    private List<Map<String, String>> dataRows(String key, String prefix) {
        return switch (key) {
            case SitePackage.TAGS -> siteData.read(SiteTableSql.tagTable(prefix));
            case SitePackage.CONTENT_TAG -> siteData.read(SiteTableSql.tagRelationTable(prefix));
            case SitePackage.FILES -> siteData.read(SiteTableSql.fileTable(prefix));
            case SitePackage.FILE_USAGE -> siteData.read(SiteTableSql.fileUsageTable(prefix));
            case SitePackage.LINKS -> siteData.read(SiteTableSql.linkTable(prefix));
            default -> throw new IllegalArgumentException("不认识的零散表：" + key);
        };
    }

    /**
     * 删掉站点原有的全部内容：栏目连同数据表、字段、模板，站点自己的几张表（标签、附件登记这些）清空，
     * 模板文件夹、静态文件夹（样式、上传的文件、生成好的页面）删掉，再把站点要用的公用模板和脚本补回来。
     */
    private void clearSite(Site site) {
        int siteId = site.getId();
        String prefix = site.getPrefix();
        // 倒着删：下级栏目排在它的大栏目后面，先删下级，大栏目才删得掉
        List<Category> existing = new ArrayList<>(categoryService.list(siteId));
        Collections.reverse(existing);
        for (Category category : existing) {
            // 数据表先删掉，栏目里有内容也能删
            siteData.dropTable(category.getTableName());
            categoryService.delete(siteId, category.getId());
        }
        schema.dropSiteTables(prefix);
        schema.createSiteTables(prefix);
        templateStore.deleteSite(prefix);
        staticStore.deleteSite(prefix);
        templateStore.ensureSiteFiles(prefix);
        siteAssets.ensure(prefix);
    }

    /** 动手之前先把清单查一遍：类型都要认识，英文代号和编号不能重复，内容文件都要对得上栏目 */
    /** 包里的模板写法都得没错，有错的话一个都不导，站点原有的内容还在 */
    private void checkTemplates(SitePackage sitePackage) {
        for (Map.Entry<String, String> template : sitePackage.getTemplates().entrySet()) {
            try {
                templateService.check(template.getValue());
            } catch (BusinessException e) {
                throw new BusinessException("包里的模板 " + template.getKey() + " 有错：" + e.getMessage());
            }
        }
    }

    private void checkCategories(SitePackage sitePackage) {
        Set<String> codes = new HashSet<>();
        Set<Integer> ids = new HashSet<>();
        for (SitePackage.CategoryEntry entry : sitePackage.getCategories()) {
            String label = "包里的栏目「" + entry.getName() + "」";
            if (entry.getId() == null || !ids.add(entry.getId())) {
                throw new BusinessException(label + "的编号没有填或者和别的栏目重复了");
            }
            if (entry.getCode() == null || !codes.add(entry.getCode())) {
                throw new BusinessException(label + "的英文代号没有填或者和别的栏目重复了");
            }
            if (typeService.typeName(entry.getTypeCode()) == null) {
                throw new BusinessException(label + "的类型（" + entry.getTypeCode() + "）这个程序不认识，导不进来");
            }
        }
        for (SitePackage.CategoryEntry entry : sitePackage.getCategories()) {
            if (entry.getParentCode() == null) {
                continue;
            }
            SitePackage.CategoryEntry parent = sitePackage.getCategories().stream()
                    .filter(item -> entry.getParentCode().equals(item.getCode())).findFirst().orElse(null);
            if (parent == null || parent.getParentCode() != null) {
                throw new BusinessException("包里的栏目「" + entry.getName() + "」的上级栏目（" + entry.getParentCode()
                        + "）包里没有，或者它自己也是下级栏目");
            }
        }
        for (String code : sitePackage.getContents().keySet()) {
            if (!codes.contains(code)) {
                throw new BusinessException("包里有一份内容数据（content/" + code + ".json）找不到对应的栏目");
            }
        }
    }

    /** 照清单建栏目，先建大栏目再建下级栏目，返回"包里的栏目编号 → 新建好的栏目" */
    private Map<Integer, Category> createCategories(int siteId, SitePackage sitePackage) {
        Map<Integer, Category> categories = new HashMap<>();
        Map<String, Category> byCode = new HashMap<>();
        for (boolean children : List.of(false, true)) {
            for (SitePackage.CategoryEntry entry : sitePackage.getCategories()) {
                if ((entry.getParentCode() != null) != children) {
                    continue;
                }
                Category category = categoryEntries.categoryOf(siteId, entry);
                // 先按默认的建，模板文件放好以后再照包里的绑上（见 bindTemplates）
                category.setListTemplate(null);
                category.setDetailTemplate(null);
                if (children) {
                    category.setParentId(byCode.get(entry.getParentCode()).getId());
                }
                typeService.createCategory(category, entry.getTypeCode());
                categories.put(entry.getId(), category);
                byCode.put(category.getCode(), category);
            }
        }
        return categories;
    }

    /**
     * 把每个栏目的内容数据插进它的数据表（下级栏目插进上级的表），每行记上它现在属于的栏目编号。
     * 内容编号照原样，别的表里引用内容的编号就不用改
     */
    private void importContents(SitePackage sitePackage, Map<Integer, Category> categories) {
        for (SitePackage.CategoryEntry entry : sitePackage.getCategories()) {
            List<Map<String, String>> rows = sitePackage.getContents().getOrDefault(entry.getCode(), List.of());
            if (!rows.isEmpty()) {
                Category category = categories.get(entry.getId());
                rows.forEach(row -> row.put("category_id", String.valueOf(category.getId())));
                siteData.insert(category.getTableName(), rows);
            }
        }
    }

    /**
     * 导入标签、附件记录、友情链接这些零散的数据。这几张表是站点自己的，导入前已经清空，编号照原样；
     * 只有栏目是新建的、编号变了，标签关系和图片使用里的栏目编号要换成新的。
     */
    private void importData(SitePackage sitePackage, String prefix, Map<Integer, Category> categories) {
        siteData.insert(SiteTableSql.tagTable(prefix), siteRows(sitePackage, SitePackage.TAGS));
        List<Map<String, String>> relations = data(sitePackage, SitePackage.CONTENT_TAG);
        for (Map<String, String> row : relations) {
            row.put("category_id", String.valueOf(newCategoryId(row, categories)));
        }
        siteData.insert(SiteTableSql.tagRelationTable(prefix), relations);
        siteData.insert(SiteTableSql.fileTable(prefix), siteRows(sitePackage, SitePackage.FILES));
        List<Map<String, String>> usage = data(sitePackage, SitePackage.FILE_USAGE);
        for (Map<String, String> row : usage) {
            row.put("category_id", String.valueOf(newCategoryId(row, categories)));
        }
        siteData.insert(SiteTableSql.fileUsageTable(prefix), usage);
        siteData.insert(SiteTableSql.linkTable(prefix), data(sitePackage, SitePackage.LINKS));
    }

    /** 标签、附件以前放在所有站点共用的表里，那时导出的包每行还带着站点编号，站点自己的表里没有这一列 */
    private List<Map<String, String>> siteRows(SitePackage sitePackage, String key) {
        List<Map<String, String>> rows = data(sitePackage, key);
        rows.forEach(row -> row.remove("site_id"));
        return rows;
    }

    /** 放进模板、样式和上传的文件，缺的公用模板照程序自带的补上 */
    private void importFiles(Site site, SitePackage sitePackage) {
        String prefix = site.getPrefix();
        for (Map.Entry<String, String> template : sitePackage.getTemplates().entrySet()) {
            templateStore.write(prefix + "/" + template.getKey(), template.getValue());
        }
        for (Map.Entry<String, byte[]> file : sitePackage.getThemeFiles().entrySet()) {
            staticStore.write(prefix, file.getKey(), file.getValue());
        }
        for (Map.Entry<String, byte[]> file : sitePackage.getUploadFiles().entrySet()) {
            staticStore.write(prefix, file.getKey(), file.getValue());
        }
        templateStore.ensureSiteFiles(prefix);
        siteAssets.ensure(prefix);
    }

    /**
     * 栏目记成包里说的模板。建栏目时先给每个栏目单独建了一套默认模板，包里的栏目用的是别的模板时，
     * 那套默认的就没人用了、包里也没有，删掉，不留在模板管理里
     */
    private void bindTemplates(Site site, SitePackage sitePackage, Map<Integer, Category> categories) {
        String prefix = site.getPrefix();
        Set<String> madeOnCreate = new HashSet<>();
        for (Category category : categories.values()) {
            madeOnCreate.add(category.getListTemplate());
            madeOnCreate.add(category.getDetailTemplate());
        }
        for (SitePackage.CategoryEntry entry : sitePackage.getCategories()) {
            templates.bindImported(categories.get(entry.getId()), prefix, entry.getListTemplate(),
                    entry.getDetailTemplate());
        }
        for (String file : madeOnCreate) {
            if (file != null && !sitePackage.getTemplates().containsKey(file)
                    && templates.usedBy(site.getId(), file).isEmpty()) {
                templates.delete(site.getId(), prefix, file);
            }
        }
    }

    /** 站点设置跟着包搬过来。域名还用目标站点自己的，不搬 */
    private void applySiteSettings(Site site, SitePackage.SiteSettings settings) {
        if (settings == null || settings.getName() == null || settings.getName().isBlank()) {
            return;
        }
        site.setName(settings.getName());
        site.setTitle(settings.getTitle());
        site.setKeywords(settings.getKeywords());
        site.setDescription(settings.getDescription());
        siteService.save(site);
    }

    private int newCategoryId(Map<String, String> row, Map<Integer, Category> categories) {
        String text = row.get("category_id");
        if (text == null) {
            throw new BusinessException("包里的数据缺少栏目编号");
        }
        Category category = categories.get(Integer.parseInt(text));
        if (category == null) {
            throw new BusinessException("包里的数据指向一个不存在的栏目（编号 " + text + "）");
        }
        return category.getId();
    }

    private List<Map<String, String>> data(SitePackage sitePackage, String key) {
        return sitePackage.getData().getOrDefault(key, List.of());
    }



    private Site requireSite(int siteId) {
        Site site = siteService.find(siteId);
        if (site == null || site.getDomain() == null) {
            throw new BusinessException("站点不存在，或者还没有填域名");
        }
        return site;
    }
}
