package com.kaifa.cms.front;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.kaifa.cms.template.SiteTemplateStore;

/**
 * 站点静态文件夹里由程序放进去的东西：站点的样式（theme/front.css）和前台用的脚本
 * （assets/front/ 里的浏览量脚本 views.js、访问统计脚本 stat.js）。
 * 样式每个站点各有一份，可以在栏目管理的"公用模板"里改，第一次用到时从程序自带的默认样式复制；
 * 脚本是程序的一部分，用户不改，和程序自带的不一样时就换成自带的（程序升级以后自动跟上）。
 */
@Component
public class SiteAssets {

    /** 程序自带的默认样式、脚本，和默认模板放在一起 */
    private static final String DEFAULT_STYLE = "front.css";
    /** 程序自带的前台脚本：自带的文件名 → 网址 */
    private static final Map<String, String> SCRIPTS = Map.of("views.js", FrontUrls.VIEWS_SCRIPT,
            "stat.js", FrontUrls.STAT_SCRIPT);

    private final StaticStore store;
    private final SiteTemplateStore templateStore;

    public SiteAssets(StaticStore store, SiteTemplateStore templateStore) {
        this.store = store;
        this.templateStore = templateStore;
    }

    /** 保证站点的样式和脚本都在。prefix 是站点的前缀（域名），也就是它的静态文件夹的名字 */
    public void ensure(String prefix) {
        if (store.find(prefix, styleFile()) == null) {
            store.writeText(prefix, styleFile(), templateStore.readDefault(DEFAULT_STYLE));
        }
        SCRIPTS.forEach((name, url) -> {
            String script = templateStore.readDefault(name);
            String scriptFile = FrontUrls.fileOf(url);
            if (!script.equals(store.readText(prefix, scriptFile))) {
                store.writeText(prefix, scriptFile, script);
            }
        });
    }

    /** 样式文件在站点静态文件夹里的位置 */
    public String styleFile() {
        return FrontUrls.fileOf(FrontUrls.STYLE);
    }

    /** 读站点的样式，还没有时先从默认样式复制一份 */
    public String readStyle(String prefix) {
        ensure(prefix);
        return store.readText(prefix, styleFile());
    }

    public void writeStyle(String prefix, String css) {
        store.writeText(prefix, styleFile(), css);
    }
}
