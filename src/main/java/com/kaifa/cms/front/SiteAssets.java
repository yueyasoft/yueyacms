package com.kaifa.cms.front;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.template.SiteTemplateStore;

/**
 * 站点静态文件夹里由程序放进去的东西：站点的样式（theme/front.css）和前台用的脚本
 * （assets/front/ 里的浏览量脚本 views.js、访问统计脚本 stat.js）。
 * 样式每个站点各有一份，可以在"公用模板"里改，新建站点时从程序自带的默认样式复制一份，以后不在了就报错；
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

    /** 新建站点时用：放进默认样式和前台脚本。prefix 是站点的前缀（域名），也就是它的静态文件夹的名字 */
    public void create(String prefix) {
        store.writeText(prefix, styleFile(), templateStore.readDefault(DEFAULT_STYLE));
        syncScripts(prefix);
    }

    /** 前台脚本是程序的一部分：站点文件夹里的和程序自带的不一样就换成自带的 */
    public void syncScripts(String prefix) {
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

    /** 读站点的样式，文件不在了就报错 */
    public String readStyle(String prefix) {
        String css = store.readText(prefix, styleFile());
        if (css == null) {
            throw new BusinessException("站点的样式文件不存在：" + prefix + "/" + styleFile());
        }
        return css;
    }

    public void writeStyle(String prefix, String css) {
        store.writeText(prefix, styleFile(), css);
    }
}
