package com.kaifa.cms.template;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 一个站点的公用模板：不属于哪个栏目、整个站点共用的模板文件，都在这个站点的模板文件夹里。
 * 固定的几个（首页、公共外框、页头导航、底部、标签页、搜索结果页、找不到页面）由程序建好，不能删；
 * 另外可以自己起名新建（比如 sidebar），别的模板里写 &lt;#include "sidebar.ftlh"&gt; 引用，不用了可以删。
 * 自己起的名字只能用小写字母、数字和短横线，所以不会和栏目的模板（名字里有下划线）撞名。
 */
@Service
public class SharedTemplateService {

    private static final Pattern CUSTOM_NAME = Pattern.compile("[a-z0-9][a-z0-9-]{0,49}");
    private static final String SUFFIX = ".ftlh";

    private final SiteService siteService;
    private final SiteTemplateStore store;
    private final TemplateService templateService;

    public SharedTemplateService(SiteService siteService, SiteTemplateStore store, TemplateService templateService) {
        this.siteService = siteService;
        this.store = store;
        this.templateService = templateService;
    }

    /** 这个站点自己新建的公用模板的名字（不带 .ftlh），按名字排好 */
    public List<String> customNames(int siteId) {
        return store.customNames(site(siteId).getPrefix());
    }

    /** 是不是固定的那几个公用模板之一 */
    public boolean isFixed(String name) {
        return SiteTemplateStore.SITE_KINDS.contains(name);
    }

    /** 公用模板的文件。固定的还没有时先从默认模板复制一份；自己建的不存在时返回 null */
    public String file(int siteId, String name) {
        Site site = site(siteId);
        if (isFixed(name)) {
            return siteService.templateFile(site, name);
        }
        if (name == null || !CUSTOM_NAME.matcher(name).matches()) {
            return null;
        }
        String file = store.siteFile(site.getPrefix(), name);
        return store.exists(file) ? file : null;
    }

    /** 新建一个自己起名的公用模板，返回整理过的名字 */
    public String create(int siteId, String input) {
        String name = input == null ? "" : input.trim();
        if (name.endsWith(SUFFIX)) {
            name = name.substring(0, name.length() - SUFFIX.length());
        }
        if (!CUSTOM_NAME.matcher(name).matches()) {
            throw new BusinessException("名字只能用小写字母、数字和短横线，以字母或数字开头，最长 50 个字符，例如 sidebar");
        }
        if (isFixed(name)) {
            throw new BusinessException("名字 " + name + " 是固定的公用模板，已经有了，请换一个");
        }
        String file = store.siteFile(site(siteId).getPrefix(), name);
        if (store.exists(file)) {
            throw new BusinessException("已经有叫 " + name + " 的公用模板了，请换一个名字");
        }
        store.write(file, "<#-- 自己建的公用模板。别的模板里写 <#include \"" + name + SUFFIX
                + "\"> 就能把这里的内容放进去 -->\n");
        return name;
    }

    /** 删除一个自己建的公用模板，返回删掉的文件；固定的不能删 */
    public String delete(int siteId, String name) {
        if (isFixed(name)) {
            throw new BusinessException("固定的公用模板不能删除");
        }
        String file = file(siteId, name);
        if (file == null) {
            throw new BusinessException("这个公用模板不存在，可能已被删除");
        }
        templateService.delete(file);
        return file;
    }

    /** 站点的前缀（域名），改样式时用 */
    public String prefix(int siteId) {
        return site(siteId).getPrefix();
    }

    private Site site(int siteId) {
        Site site = siteService.find(siteId);
        if (site == null) {
            throw new BusinessException("站点不存在，可能已被删除");
        }
        return site;
    }
}
