package com.kaifa.cms.system.https;

import java.io.IOException;
import java.security.cert.X509Certificate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 后台"https 证书"页面：给一个站点上传证书（开启 https）、换证书、删证书（关闭 https）。
 * 入口在站点管理的列表上。传上去马上生效，不用重启程序。
 */
@Controller
@RequestMapping("/admin/site/{id}/https")
@RequireMenu(SiteHttpsController.MENU)
public class SiteHttpsController {

    /** 归在站点管理菜单下 */
    static final String MENU = "site";

    private static final String VIEW = "admin/site/https";
    private static final String REDIRECT_SITES = "redirect:/admin/site";
    /** 证书、私钥文件都是几千个字的小文件，超过这个大小肯定传错了 */
    private static final int MAX_BYTES = 200 * 1024;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final SiteService siteService;
    private final CertStore certStore;
    private final CertChecker certChecker;
    private final HttpsServer httpsServer;
    private final OperateLogService operateLog;

    public SiteHttpsController(SiteService siteService, CertStore certStore, CertChecker certChecker,
            HttpsServer httpsServer, OperateLogService operateLog) {
        this.siteService = siteService;
        this.certStore = certStore;
        this.certChecker = certChecker;
        this.httpsServer = httpsServer;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String form(@PathVariable int id, Model model, RedirectAttributes redirect) {
        Site site = find(id, redirect);
        if (site == null) {
            return REDIRECT_SITES;
        }
        model.addAttribute("editingSite", site);
        X509Certificate certificate = certStore.certificate(site.getDomain());
        model.addAttribute("enabled", certificate != null);
        if (certificate != null) {
            model.addAttribute("expireDay",
                    certificate.getNotAfter().toInstant().atZone(ZoneId.systemDefault()).format(DAY));
            model.addAttribute("certNames", String.join("、", certChecker.names(certificate)));
        }
        model.addAttribute("httpsPort", httpsServer.getHttpsPort());
        model.addAttribute("httpsOpen", httpsServer.isOpen());
        model.addAttribute("httpsProblem", httpsServer.getProblem());
        return VIEW;
    }

    @PostMapping
    public String save(@PathVariable int id, @RequestParam(required = false) MultipartFile cert,
            @RequestParam(required = false) MultipartFile key, RedirectAttributes redirect) {
        Site site = find(id, redirect);
        if (site == null) {
            return REDIRECT_SITES;
        }
        try {
            certStore.save(site.getDomain(), bytes(cert, "证书文件"), bytes(key, "私钥文件"));
            httpsServer.certificateSaved(site.getDomain());
            operateLog.record(MENU, "上传 https 证书", site.getName() + "（" + site.getDomain() + "）");
            redirect.addFlashAttribute("message", "证书已经启用");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/site/" + id + "/https";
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
            operateLog.record(MENU, "删除 https 证书", site.getName() + "（" + site.getDomain() + "）");
        }
        redirect.addFlashAttribute("message", "证书已删除，这个站点的 https 关掉了，只能用 http 访问");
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

    private byte[] bytes(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择" + label);
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException(label + "太大了，是不是选错文件了");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传的" + label + "失败，请重试");
        }
    }
}
