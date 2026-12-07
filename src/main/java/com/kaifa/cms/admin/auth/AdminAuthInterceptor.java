package com.kaifa.cms.admin.auth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.kaifa.cms.admin.menu.AdminMenu;
import com.kaifa.cms.admin.menu.MenuService;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.system.https.CertStore;
import com.kaifa.cms.system.https.HttpsServer;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 后台登录检查：没登录的、账号已被删除或停用的转去登录页；已登录的把登录人和他能看到的菜单交给页面，
 * 并检查他有没有当前页面要求的菜单权限。当前站点还没填域名时，先转去填域名。
 * 后台管的是哪个站点，由访问用的域名决定（见 CurrentSite）；要管别的站点，就跳到那个站点的域名下的后台。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    /** 页面和控制器取"当前能看到的菜单"时用的名字 */
    public static final String MENUS_ATTRIBUTE = "menus";
    /** 页面取"全部站点"和"当前管理的站点编号"时用的名字，后台顶部的切换站点用它们 */
    public static final String SITES_ATTRIBUTE = "adminSites";
    public static final String SITE_ID_ATTRIBUTE = "currentSiteId";
    /** 页面取"各站点后台的地址"时用的名字：站点编号（写成文字）→ 地址。还没填域名的站点没有地址 */
    public static final String SITE_URLS_ATTRIBUTE = "adminSiteUrls";
    /** 页面取"左侧内容管理下面列的栏目"时用的名字：只有能发内容的栏目，单页栏目不在里面。账号没有内容列表菜单时不给 */
    public static final String MENU_CATEGORIES_ATTRIBUTE = "menuCategories";
    private static final String CONTENT_MENU = "content";
    private static final String ADMIN_PATH = "/admin";
    private static final int HTTP_DEFAULT_PORT = 80;
    private static final int HTTPS_DEFAULT_PORT = 443;
    private static final String SITE_PATH = "/admin/site";
    /** 当前站点还没有域名时仍然能进的地址 */
    private static final List<String> NO_DOMAIN_ALLOWED_PATHS = List.of(
            SITE_PATH, "/admin/password", "/admin/logout");

    private final MenuService menuService;
    private final AuthService authService;
    private final SiteService siteService;
    private final CurrentSite currentSite;
    private final CategoryService categoryService;
    private final CertStore certStore;
    private final HttpsServer httpsServer;

    public AdminAuthInterceptor(MenuService menuService, AuthService authService, SiteService siteService,
            CurrentSite currentSite, CategoryService categoryService, CertStore certStore, HttpsServer httpsServer) {
        this.categoryService = categoryService;
        this.certStore = certStore;
        this.httpsServer = httpsServer;
        this.menuService = menuService;
        this.authService = authService;
        this.siteService = siteService;
        this.currentSite = currentSite;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        LoginUser loginUser = null == session ? null : (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        if (loginUser != null) {
            loginUser = authService.refresh(loginUser);
            if (loginUser == null) {
                // 登录以后账号被删除或停用了：马上退出
                session.invalidate();
            } else {
                session.setAttribute(LoginUser.SESSION_KEY, loginUser);
            }
        }
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return false;
        }
        List<AdminMenu> menus = menuService.visibleMenus(loginUser.getRoleId());
        request.setAttribute(LoginUser.SESSION_KEY, loginUser);
        request.setAttribute(MENUS_ATTRIBUTE, menus);
        List<Site> sites = siteService.listBrief();
        int currentSiteId = currentSite.getId();
        request.setAttribute(SITES_ATTRIBUTE, sites);
        request.setAttribute(SITE_ID_ATTRIBUTE, currentSiteId);
        request.setAttribute(SITE_URLS_ATTRIBUTE, siteAdminUrls(request, sites));
        if (mustFillDomainFirst(request, sites, currentSiteId)) {
            response.sendRedirect(request.getContextPath() + SITE_PATH + "/" + currentSiteId + "/edit");
            return false;
        }
        String requiredMenu = requiredMenu(handler);
        if (requiredMenu != null && menuService.findVisibleMenu(menus, requiredMenu) == null) {
            throw new ForbiddenException();
        }
        if (menuService.findVisibleMenu(menus, CONTENT_MENU) != null) {
            request.setAttribute(MENU_CATEGORIES_ATTRIBUTE, categoryService.list(currentSiteId).stream()
                    .filter(category -> !categoryService.isSinglePage(category)).toList());
        }
        return true;
    }

    /**
     * 当前站点还没有域名（刚装好时自带的那个站点就是这样）时，除了站点管理、改密码、退出以外，
     * 别的页面都先不让进，转去填域名：这个站点的数据表和模板文件都要以域名开头，没有域名什么都做不了。
     */
    private boolean mustFillDomainFirst(HttpServletRequest request, List<Site> sites, int currentSiteId) {
        boolean hasDomain = sites.stream()
                .anyMatch(site -> site.getId() == currentSiteId && site.getDomain() != null);
        if (hasDomain) {
            return false;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return NO_DOMAIN_ALLOWED_PATHS.stream().noneMatch(path::startsWith);
    }

    /**
     * 各站点后台的地址：和现在访问用的协议、端口一样，只是域名换成那个站点的。
     * 例如现在是 http://a.com:8081/admin，站点 b.com 的后台就是 http://b.com:8081/admin。
     * 现在用的是 https、而那个站点没有证书时，给它的是 http 的地址。
     */
    private Map<String, String> siteAdminUrls(HttpServletRequest request, List<Site> sites) {
        boolean https = "https".equals(request.getScheme());
        Map<String, String> urls = new HashMap<>();
        for (Site site : sites) {
            if (site.getDomain() == null) {
                continue;
            }
            boolean useHttps = https && certStore.exists(site.getDomain());
            int port = useHttps || !https ? request.getServerPort() : httpsServer.getHttpPort();
            boolean defaultPort = port == (useHttps ? HTTPS_DEFAULT_PORT : HTTP_DEFAULT_PORT);
            urls.put(String.valueOf(site.getId()), (useHttps ? "https" : "http") + "://" + site.getDomain()
                    + (defaultPort ? "" : ":" + port) + request.getContextPath() + ADMIN_PATH);
        }
        return urls;
    }

    /** 取出控制器上标注的菜单代号，方法上的优先于类上的；没有标注返回 null */
    private String requiredMenu(Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return null;
        }
        RequireMenu annotation = handlerMethod.getMethodAnnotation(RequireMenu.class);
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequireMenu.class);
        }
        return annotation == null ? null : annotation.value();
    }
}
