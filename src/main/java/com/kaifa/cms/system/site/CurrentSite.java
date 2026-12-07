package com.kaifa.cms.system.site;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.StringUtils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 当前正在操作的是哪个站点。全程序都从这里取，别处不自己判断。
 * 前台、后台都只看一样：访问用的域名或 IP 是哪个站点填的，就是哪个站点；
 * 不是哪个站点填过的（包括直接用 IP、别人解析过来的域名），就是默认站点，和宝塔、IIS 的默认站点一样。
 */
@Component
public class CurrentSite {

    /** 一次请求里只算一遍，结果记在请求上 */
    private static final String RESOLVED_ATTRIBUTE = CurrentSite.class.getName() + ".id";
    /** 一个默认站点都没有时（正常不会发生：默认站点不能删）返回的编号 */
    private static final int NO_SITE_ID = 0;

    private final SiteMapper siteMapper;

    public CurrentSite(SiteMapper siteMapper) {
        this.siteMapper = siteMapper;
    }

    public int getId() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return defaultSiteId();
        }
        Object resolved = request.getAttribute(RESOLVED_ATTRIBUTE);
        if (resolved instanceof Integer id) {
            return id;
        }
        int id = domainSiteId(request);
        request.setAttribute(RESOLVED_ATTRIBUTE, id);
        return id;
    }

    private int domainSiteId(HttpServletRequest request) {
        String domain = request.getServerName() == null ? "" : request.getServerName().toLowerCase(Locale.ROOT);
        Integer siteId = siteMapper.findSiteIdByDomain(domain);
        return siteId == null ? defaultSiteId() : siteId;
    }

    private int defaultSiteId() {
        Integer id = siteMapper.findDefaultId();
        return id == null ? NO_SITE_ID : id;
    }

    private HttpServletRequest currentRequest() {
        return StringUtils.currentRequest();
    }
}
