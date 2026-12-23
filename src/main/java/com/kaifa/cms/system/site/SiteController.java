package com.kaifa.cms.system.site;

import java.security.cert.X509Certificate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.https.CertStore;
import com.kaifa.cms.system.https.HttpsServer;
import com.kaifa.cms.system.log.OperateLogService;

/**
 * 后台站点管理页面：站点的列表、新增（必须填域名）、修改、删除。
 * 站点的模板和样式在栏目管理里改，见 SharedTemplateController；https 的申请和关闭见 SiteHttpsController。
 */
@Controller
@RequestMapping("/admin/site")
@RequireMenu(SiteController.MENU)
public class SiteController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "site";

    private static final String LIST_VIEW = "admin/site/list";
    private static final String FORM_VIEW = "admin/site/form";
    private static final String REDIRECT_LIST = "redirect:/admin/site";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final SiteService siteService;
    private final OperateLogService operateLog;
    private final CertStore certStore;
    private final HttpsServer httpsServer;

    public SiteController(SiteService siteService, OperateLogService operateLog, CertStore certStore,
            HttpsServer httpsServer) {
        this.siteService = siteService;
        this.operateLog = operateLog;
        this.certStore = certStore;
        this.httpsServer = httpsServer;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("sites", siteService.list());
        model.addAttribute("httpsExpireDays", httpsExpireDays());
        model.addAttribute("httpsProblem", httpsServer.getProblem());
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return form(new Site(), model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable int id, Model model, RedirectAttributes redirect) {
        Site site = siteService.find(id);
        if (site == null) {
            redirect.addFlashAttribute("error", "站点不存在，可能已被删除");
            return REDIRECT_LIST;
        }
        return form(site, model);
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String title,
            @RequestParam(defaultValue = "") String keywords,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String domain,
            @RequestParam(defaultValue = "false") boolean enabled,
            Model model, RedirectAttributes redirect) {
        Site site = new Site();
        site.setId(id);
        site.setName(name);
        site.setDomain(domain);
        site.setTitle(title);
        site.setKeywords(keywords);
        site.setDescription(description);
        site.setEnabled(enabled);
        try {
            siteService.save(site);
        } catch (BusinessException e) {
            // 新增到一半失败时编号可能已经填上，恢复成提交时的样子，表单才会仍然按"新增"显示
            site.setId(id);
            model.addAttribute("error", e.getMessage());
            return form(site, model);
        }
        operateLog.record(MENU, id == null ? "新增站点" : "修改站点", describe(site));
        redirect.addFlashAttribute("message", "站点已保存。要让网站上跟着变，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次");
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes redirect) {
        try {
            Site deleted = siteService.delete(id);
            operateLog.record(MENU, "删除站点", describe(deleted));
            redirect.addFlashAttribute("message", "站点已删除");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    /** 开了 https 的域名 → 证书哪天到期。证书文件坏了读不出来的写"证书读不出来" */
    private Map<String, String> httpsExpireDays() {
        Map<String, String> days = new HashMap<>();
        for (String domain : certStore.domains()) {
            X509Certificate certificate = certStore.certificate(domain);
            days.put(domain, certificate == null ? "证书读不出来"
                    : certificate.getNotAfter().toInstant().atZone(ZoneId.systemDefault()).format(DAY) + " 到期");
        }
        return days;
    }

    /** 设成默认站点 */
    @PostMapping("/{id}/default")
    public String setDefault(@PathVariable int id, RedirectAttributes redirect) {
        try {
            Site site = siteService.setDefault(id);
            operateLog.record(MENU, "设为默认站点", describe(site));
            redirect.addFlashAttribute("message", "已设为默认站点");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    /** 给站点的发布接口生成密钥；已经有的话换成新的，原来的作废 */
    @PostMapping("/{id}/api-key")
    public String resetApiKey(@PathVariable int id, RedirectAttributes redirect) {
        return changeApiKey(id, true, redirect);
    }

    /** 关掉站点的发布接口 */
    @PostMapping("/{id}/api-key/clear")
    public String clearApiKey(@PathVariable int id, RedirectAttributes redirect) {
        return changeApiKey(id, false, redirect);
    }

    private String changeApiKey(int id, boolean enabled, RedirectAttributes redirect) {
        try {
            Site site = siteService.setApiKey(id, enabled);
            // 密钥本身不写进操作日志
            operateLog.record(MENU, enabled ? "生成发布接口密钥" : "关闭发布接口", describe(site));
            redirect.addFlashAttribute("message", enabled ? "发布接口的密钥已经换成新的，原来的作废了" : "发布接口已关闭");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    /**
     * 表单页里的站点叫 editingSite，免得和外框里"当前站点"的名字撞上。
     * domainFixed 表示这个站点的域名已经定下来、不能再改了。
     */
    private String form(Site site, Model model) {
        Site saved = site.getId() == null ? null : siteService.find(site.getId());
        boolean domainFixed = saved != null && saved.getDomain() != null;
        if (domainFixed) {
            site.setDomain(saved.getDomain());
        }
        model.addAttribute("editingSite", site);
        model.addAttribute("domainFixed", domainFixed);
        return FORM_VIEW;
    }

    /** 写进操作日志的站点说明：名称（域名） */
    private String describe(Site site) {
        return site.getName() + (site.getDomain() == null ? "" : "（" + site.getDomain() + "）");
    }
}
