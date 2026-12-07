package com.kaifa.cms.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 发布接口认站点、验密钥、找栏目：请求发到哪个域名就是哪个站点，带来的密钥必须和这个站点的一样。
 * 密钥放在请求头 X-Api-Key 里，或者放在参数 key 里。
 * 域名不属于任何站点的请求一律不收，免得把内容发进别的站点；栏目也只在这个站点里找。
 */
@Component
public class ApiSite {

    private static final String KEY_HEADER = "X-Api-Key";
    private static final String KEY_PARAMETER = "key";

    private final CurrentSite currentSite;
    private final SiteService siteService;
    private final CategoryService categoryService;

    public ApiSite(CurrentSite currentSite, SiteService siteService, CategoryService categoryService) {
        this.currentSite = currentSite;
        this.siteService = siteService;
        this.categoryService = categoryService;
    }

    /** 这次请求是发给哪个站点的。密钥不对、站点没开发布接口、域名不是任何站点的，都报 ApiKeyException */
    public Site require(HttpServletRequest request) {
        Site site = siteService.find(currentSite.getId());
        if (site == null || site.getDomain() == null || !site.getDomain().equalsIgnoreCase(request.getServerName())) {
            throw new ApiKeyException("这个域名不是任何站点的，请把地址里的域名换成站点的域名");
        }
        if (site.getApiKey() == null) {
            throw new ApiKeyException("这个站点没开发布接口，请先到后台「站点管理」里开通");
        }
        String given = request.getHeader(KEY_HEADER);
        if (given == null) {
            given = request.getParameter(KEY_PARAMETER);
        }
        if (given == null || !MessageDigest.isEqual(given.trim().getBytes(StandardCharsets.UTF_8),
                site.getApiKey().getBytes(StandardCharsets.UTF_8))) {
            throw new ApiKeyException("密钥不对");
        }
        return site;
    }

    /** 站点里能发内容的栏目（单页栏目不发内容，不算），按排序数字从小到大 */
    public List<Category> writableCategories(Site site) {
        return categoryService.list(site.getId()).stream()
                .filter(category -> !categoryService.isSinglePage(category))
                .toList();
    }

    /** 按英文代号找站点里能发内容的栏目，找不到、是单页栏目都报错 */
    public Category requireCategory(Site site, String code) {
        String wanted = code == null ? "" : code.trim();
        if (wanted.isEmpty()) {
            throw new BusinessException("请用 category 指明是哪个栏目，写栏目的英文代号");
        }
        Category found = categoryService.list(site.getId()).stream()
                .filter(category -> category.getCode().equals(wanted))
                .findFirst()
                .orElseThrow(() -> new BusinessException("这个站点没有英文代号是 " + wanted + " 的栏目"));
        if (categoryService.isSinglePage(found)) {
            throw new BusinessException("栏目「" + found.getName() + "」是单页栏目，不发内容");
        }
        return found;
    }
}
