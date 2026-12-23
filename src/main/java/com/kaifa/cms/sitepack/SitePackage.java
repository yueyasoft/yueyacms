package com.kaifa.cms.sitepack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一个"站点数据包"里装的东西：整站搬迁用。
 * 站点设置、栏目、每个栏目的内容数据表、标签、附件记录、友情链接、上传的文件，
 * 加上模板文件和样式文件夹里的文件。生成好的静态页面不在包里，导入后重新生成。
 * <p>
 * 包是一个 zip 压缩文件，里面：
 * site.json 是站点设置和栏目清单；template/ 下面是模板文件；theme/ 下面是样式文件夹里的文件；
 * upload/ 下面是上传的图片和附件；content/栏目英文代号.json 是一个栏目数据表里的全部内容；
 * data/ 下面是标签、附件记录、友情链接这些零散的表。
 * 包里不带域名：栏目的数据表到了新机器上按那边站点的域名另起名字。
 */
public class SitePackage {

    /** 写在 site.json 里的记号和版本，导入时靠它认出这是不是站点数据包 */
    public static final String FORMAT = "cms-site-package";
    /** 2 号起装整站数据；1 号只装栏目和模板，不再接受 */
    public static final int VERSION = 2;

    /** data/ 下面几张零散表的代号，也是包里的文件名（不带 .json） */
    public static final String TAGS = "tags";
    public static final String CONTENT_TAG = "content-tag";
    public static final String FILES = "files";
    public static final String FILE_USAGE = "file-usage";
    public static final String LINKS = "links";

    /** 站点自己的设置。域名不在这里：导入时用目标站点自己的域名 */
    private SiteSettings site = new SiteSettings();
    /** 栏目清单，按排序数字从小到大 */
    private final List<CategoryEntry> categories = new ArrayList<>();
    /** 每个栏目的数据表：栏目英文代号 → 一行一行内容。键是栏目英文代号 */
    private final Map<String, List<Map<String, String>>> contents = new LinkedHashMap<>();
    /** 站点自己的几张零散表：TAGS、CONTENT_TAG…… → 一行一行数据 */
    private final Map<String, List<Map<String, String>>> data = new LinkedHashMap<>();
    /** 模板文件：文件名（例如 home.ftlh）→ 内容 */
    private final Map<String, String> templates = new LinkedHashMap<>();
    /** 样式文件夹里的文件：在站点静态文件夹里的位置（例如 theme/front.css）→ 内容 */
    private final Map<String, byte[]> themeFiles = new LinkedHashMap<>();
    /** 上传的文件：在站点静态文件夹里的位置（例如 upload/202612/xxxx.png）→ 内容 */
    private final Map<String, byte[]> uploadFiles = new LinkedHashMap<>();

    public SiteSettings getSite() {
        return site;
    }

    public void setSite(SiteSettings site) {
        this.site = site;
    }

    public List<CategoryEntry> getCategories() {
        return categories;
    }

    public Map<String, List<Map<String, String>>> getContents() {
        return contents;
    }

    public Map<String, List<Map<String, String>>> getData() {
        return data;
    }

    public Map<String, String> getTemplates() {
        return templates;
    }

    public Map<String, byte[]> getThemeFiles() {
        return themeFiles;
    }

    public Map<String, byte[]> getUploadFiles() {
        return uploadFiles;
    }

    /** 站点设置里会跟着包搬走的那几项 */
    public static class SiteSettings {

        private String name;
        private String title;
        private String keywords;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getKeywords() {
            return keywords;
        }

        public void setKeywords(String keywords) {
            this.keywords = keywords;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    /**
     * 栏目清单里的一个栏目。栏目自己的字段不用单独记：字段是照栏目类型建的，记下类型就够了。
     * id 是导出时这个栏目的编号，导入时用来把内容、标签关系里的栏目编号换成新编号。
     */
    public static class CategoryEntry {

        private Integer id;
        private String name;
        private String code;
        /** 上级栏目的英文代号，大栏目没有（null）。下级栏目和上级共用数据表 */
        private String parentCode;
        /** 栏目类型的代号（文章、产品、单页……） */
        private String typeCode;
        private String title;
        private String keywords;
        private String description;
        private int sort;
        private boolean visible = true;
        private int pageSize;
        /** 栏目用的列表模板（单页栏目是单页模板）和内容模板的文件名。单页栏目没有内容模板；别的都必须写，文件得在包里 */
        private String listTemplate;
        private String detailTemplate;
        /** 专题栏目调用哪个栏目的内容，写那个栏目的英文代号；别的类型的栏目没有（null） */
        private String sourceCode;

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public String getParentCode() {
            return parentCode;
        }

        public void setParentCode(String parentCode) {
            this.parentCode = parentCode;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getTypeCode() {
            return typeCode;
        }

        public void setTypeCode(String typeCode) {
            this.typeCode = typeCode;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getKeywords() {
            return keywords;
        }

        public void setKeywords(String keywords) {
            this.keywords = keywords;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public int getSort() {
            return sort;
        }

        public void setSort(int sort) {
            this.sort = sort;
        }

        public boolean isVisible() {
            return visible;
        }

        public void setVisible(boolean visible) {
            this.visible = visible;
        }

        public int getPageSize() {
            return pageSize;
        }

        public void setPageSize(int pageSize) {
            this.pageSize = pageSize;
        }

        public String getListTemplate() {
            return listTemplate;
        }

        public void setListTemplate(String listTemplate) {
            this.listTemplate = listTemplate;
        }

        public String getDetailTemplate() {
            return detailTemplate;
        }

        public void setDetailTemplate(String detailTemplate) {
            this.detailTemplate = detailTemplate;
        }

        public String getSourceCode() {
            return sourceCode;
        }

        public void setSourceCode(String sourceCode) {
            this.sourceCode = sourceCode;
        }
    }
}
