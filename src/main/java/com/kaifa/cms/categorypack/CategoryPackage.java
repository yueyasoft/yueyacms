package com.kaifa.cms.categorypack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.kaifa.cms.sitepack.SitePackage;

/**
 * 一个"栏目包"里装的东西：开发时把一个或几个栏目搬到别的站点用。
 * 只有栏目设置、这些栏目用的栏目模板（列表、单页、内容模板），加上导出时勾选的样式文件夹里的文件。
 * 不带内容，也不带公用模板（首页、外框、页头、底部这些）。
 * <p>
 * 包是一个 zip 压缩文件：category.json 是栏目清单；template/ 下面是模板文件；theme/ 下面是样式文件夹里的文件。
 */
public class CategoryPackage {

    /** 写在 category.json 里的记号和版本，导入时靠它认出这是不是栏目包 */
    public static final String FORMAT = "cms-category-package";
    public static final int VERSION = 1;

    /** 栏目清单。和整站包用同一种写法，栏目编号不用 */
    private final List<SitePackage.CategoryEntry> categories = new ArrayList<>();
    /** 模板文件：文件名（例如 list_news.ftlh）→ 内容 */
    private final Map<String, String> templates = new LinkedHashMap<>();
    /** 样式文件夹里的文件：在站点静态文件夹里的位置（例如 theme/docs.css）→ 内容 */
    private final Map<String, byte[]> themeFiles = new LinkedHashMap<>();

    public List<SitePackage.CategoryEntry> getCategories() {
        return categories;
    }

    public Map<String, String> getTemplates() {
        return templates;
    }

    public Map<String, byte[]> getThemeFiles() {
        return themeFiles;
    }
}
