package com.kaifa.cms.admin.page;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;

import com.kaifa.cms.admin.auth.AdminAuthInterceptor;
import com.kaifa.cms.admin.auth.ForbiddenException;
import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.menu.AdminMenu;
import com.kaifa.cms.admin.menu.MenuService;
import com.kaifa.cms.system.role.RoleService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台框架页面：首页，以及各菜单暂时对应的空白页。
 * 某个菜单的功能做好后，它会有自己的控制器，不再走这里的空白页。
 */
@Controller
public class AdminPageController {

    private final MenuService menuService;
    private final DashboardService dashboardService;
    private final CurrentSite currentSite;
    private final RoleService roleService;

    public AdminPageController(MenuService menuService, DashboardService dashboardService, CurrentSite currentSite,
            RoleService roleService) {
        this.menuService = menuService;
        this.dashboardService = dashboardService;
        this.currentSite = currentSite;
        this.roleService = roleService;
    }

    @GetMapping({ "/admin", "/admin/" })
    public String index(@RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, Model model) {
        int siteId = currentSite.getId();

        model.addAttribute("siteOverview", dashboardService.siteOverview(siteId));
        model.addAttribute("todayStats", dashboardService.todayStats(siteId));
        model.addAttribute("systemInfo", dashboardService.systemInfo());

        // 自己发布的内容要审核的人，没有审核权，不显示待审核数；能审核的人看到有几条等着审
        if (!roleService.needsReview(loginUser.getRoleId())) {
            model.addAttribute("pendingCount", dashboardService.pendingCount(siteId));
        }

        return "admin/index";
    }

    @GetMapping("/admin/page/{code}")
    public String blankPage(@PathVariable String code,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus, Model model) {
        AdminMenu menu = menuService.findVisibleMenu(menus, code);
        if (menu == null) {
            throw new ForbiddenException();
        }
        model.addAttribute("menu", menu);
        return "admin/blank";
    }
}
