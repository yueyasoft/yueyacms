package com.kaifa.cms.system.https;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 站点管理列表上 https 那一栏的两个操作：申请证书（开启 https，已经开了就是换一张新的）、关闭 https。
 * 申请到马上生效，不用重启程序。快到期的证书由 CertRenewer 每天自动续。
 */
@Controller
@RequestMapping("/admin/site/{id}/https")
@RequireMenu(SiteHttpsController.MENU)
public class SiteHttpsController {

    /** 归在站点管理菜单下 */
    static final String MENU = "site";

    private static final String REDIRECT_SITES = "redirect:/admin/site";

    private final SiteService siteService;
    private final CertStore certStore;
    private final CertIssuer certIssuer;
    private final HttpsServer httpsServer;
    private final OperateLogService operateLog;

    public SiteHttpsController(SiteService siteService, CertStore certStore, CertIssuer certIssuer,
            HttpsServer httpsServer, OperateLogService operateLog) {
        this.siteService = siteService;
        this.certStore = certStore;
        this.certIssuer = certIssuer;
        this.httpsServer = httpsServer;
        this.operateLog = operateLog;
    }

    @PostMapping("/apply")
    public String apply(@PathVariable int id, RedirectAttributes redirect) {
        Site site = find(id, redirect);
        if (site == null) {
            return REDIRECT_SITES;
        }
        try {
            certIssuer.issue(site.getDomain());
            operateLog.record(MENU, "申请 https 证书", describe(site));
            if (httpsServer.getProblem() == null) {
                redirect.addFlashAttribute("message", "证书已经启用");
            }
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_SITES;
    }

    @PostMapping("/delete")
    public String delete(@PathVariable int id, RedirectAttributes redirect) {
        Site site = find(id, redirect);
        if (site == null) {
            return REDIRECT_SITES;
        }
        if (certStore.exists(site.getDomain())) {
            certStore.delete(site.getDomain());
            httpsServer.certificateDeleted();
            operateLog.record(MENU, "关闭 https", describe(site));
        }
        redirect.addFlashAttribute("message", "https 已关闭");
        return REDIRECT_SITES;
    }

    /** 站点不存在或者还没填域名，都先放一条提示，返回 null */
    private Site find(int id, RedirectAttributes redirect) {
        Site site = siteService.find(id);
        if (site == null || site.getDomain() == null) {
            redirect.addFlashAttribute("error", site == null ? "站点不存在，可能已被删除" : "这个站点还没有域名，请先填上域名");
            return null;
        }
        return site;
    }

    private String describe(Site site) {
        return site.getName() + "（" + site.getDomain() + "）";
    }
}
