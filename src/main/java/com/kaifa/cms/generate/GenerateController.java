package com.kaifa.cms.generate;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 后台"生成静态"页面：给当前站点生成首页、栏目页、内容页、标签页、404 页面、网站地图，
 * 一个按钮只生成一类，没有一次全部生成的按钮；并显示生成的进度和结果。
 * 生成在后台任务里做（GenerateJobs），点了按钮马上回到本页，页面上的脚本隔一会儿来问一次进度。
 */
@Controller
@RequestMapping("/admin/generate")
@RequireMenu(GenerateController.MENU)
public class GenerateController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "generate";

    private static final String REDIRECT = "redirect:/admin/generate";

    private final StaticGenerator generator;
    private final SitemapGenerator sitemapGenerator;
    private final GenerateJobs jobs;
    private final SiteService siteService;
    private final CategoryService categoryService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public GenerateController(StaticGenerator generator, SitemapGenerator sitemapGenerator, GenerateJobs jobs,
            SiteService siteService, CategoryService categoryService, CurrentSite currentSite,
            OperateLogService operateLog) {
        this.generator = generator;
        this.sitemapGenerator = sitemapGenerator;
        this.jobs = jobs;
        this.siteService = siteService;
        this.categoryService = categoryService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("generateSite", siteService.find(currentSite.getId()));
        model.addAttribute("categories", categoryService.visibleFlat(currentSite.getId()));
        model.addAttribute("status", jobs.status());
        return "admin/generate/index";
    }

    /** 页面上的脚本来问进度 */
    @GetMapping("/status")
    @ResponseBody
    public Map<String, Object> status() {
        return jobs.status();
    }

    @PostMapping("/home")
    public String home(RedirectAttributes redirect) {
        return startForSite("生成首页", generator::home, redirect);
    }

    /** 所有栏目的栏目页 */
    @PostMapping("/categories")
    public String categories(RedirectAttributes redirect) {
        return startForSite("生成栏目", generator::categoryPages, redirect);
    }

    /** 所有栏目的内容页 */
    @PostMapping("/contents")
    public String contents(RedirectAttributes redirect) {
        return startForSite("生成内容", generator::contentPages, redirect);
    }

    @PostMapping("/tags")
    public String tags(RedirectAttributes redirect) {
        return startForSite("生成标签", generator::tagPages, redirect);
    }

    @PostMapping("/not-found")
    public String notFound(RedirectAttributes redirect) {
        return startForSite("生成404页面", generator::notFound, redirect);
    }

    @PostMapping("/sitemap")
    public String sitemap(RedirectAttributes redirect) {
        Site site = siteService.find(currentSite.getId());
        if (site != null && !sitemapGenerator.ready(site)) {
            redirect.addFlashAttribute("error", "这个站点还没有填域名，地图里要写完整网址，请先到站点管理填上域名");
            return REDIRECT;
        }
        return startForSite("生成地图", sitemapGenerator::site, redirect);
    }

    /** 一个栏目的栏目页 */
    @PostMapping("/category/{categoryId}/pages")
    public String categoryPages(@PathVariable int categoryId, RedirectAttributes redirect) {
        return startForCategory("生成栏目页", categoryId, generator::categoryPages, redirect);
    }

    /** 一个栏目的内容页 */
    @PostMapping("/category/{categoryId}/contents")
    public String categoryContents(@PathVariable int categoryId, RedirectAttributes redirect) {
        return startForCategory("生成内容页", categoryId, generator::contentPages, redirect);
    }

    /** 给当前站点做一件事。action 是做什么（生成首页、生成栏目……） */
    private String startForSite(String action, BiConsumer<Site, GenerateReport> work, RedirectAttributes redirect) {
        Site site = siteService.find(currentSite.getId());
        if (site == null) {
            return siteMissing(redirect);
        }
        return start(action, site, site.getName(), report -> work.accept(site, report), redirect);
    }

    /** 给当前站点的一个栏目做一件事 */
    private String startForCategory(String action, int categoryId, CategoryWork work, RedirectAttributes redirect) {
        Site site = siteService.find(currentSite.getId());
        if (site == null) {
            return siteMissing(redirect);
        }
        Category category = categoryService.find(site.getId(), categoryId);
        if (category == null) {
            redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
            return REDIRECT;
        }
        return start(action + "「" + category.getName() + "」", site, site.getName() + " " + category.getName(),
                report -> work.run(site, category, report), redirect);
    }

    /** 针对一个栏目的生成 */
    private interface CategoryWork {
        void run(Site site, Category category, GenerateReport report);
    }

    /** action 是做什么（生成首页、生成栏目……），logDetail 是写进操作日志的说明 */
    private String start(String action, Site site, String logDetail, Consumer<GenerateReport> work,
            RedirectAttributes redirect) {
        if (jobs.start("站点「" + site.getName() + "」：" + action, work)) {
            operateLog.record(MENU, action, logDetail);
        } else {
            redirect.addFlashAttribute("error", "上一次生成还没做完，请等它做完再点");
        }
        return REDIRECT;
    }

    private String siteMissing(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "站点不存在，可能已被删除");
        return REDIRECT;
    }
}
