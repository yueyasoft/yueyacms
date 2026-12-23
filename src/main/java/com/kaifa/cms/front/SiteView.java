package com.kaifa.cms.front;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.system.site.Site;

/**
 * 一个站点前台每个页面都要用的东西：站点、站点的全部栏目、模板里共用的那几样。
 * 生成一批页面时只准备一次，各个页面接着用。
 * 这里的栏目都带着上下级（大栏目的 children、下级栏目的 parent），前台页面一律用这里的栏目。
 */
public class SiteView {

    private final Site site;
    private final List<Category> categories;
    private final Map<String, Object> shared;

    SiteView(Site site, List<Category> categories, Map<String, Object> shared) {
        this.site = site;
        this.categories = categories;
        this.shared = shared;
    }

    /** 编号是 id 的栏目（带着上下级）；没有返回 null */
    public Category find(int id) {
        return categories.stream().filter(item -> item.getId() == id).findFirst().orElse(null);
    }

    public Site getSite() {
        return site;
    }

    /** 站点的全部栏目，大栏目和下级栏目都在里面，大栏目后面紧跟着它的下级栏目。导航不显示的也在 */
    public List<Category> getCategories() {
        return categories;
    }

    /** 往共用的那几样里再放一样。只在 FrontPages 打开站点、还没开始拼页面时用 */
    void share(String key, Object value) {
        shared.put(key, value);
    }

    /** 给一个页面准备一份新的数据，里面先放好共用的那几样，页面自己的东西再往里加 */
    Map<String, Object> model() {
        return new HashMap<>(shared);
    }
}
