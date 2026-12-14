package com.kaifa.cms.sitepack;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.system.log.OperateLogService;

import jakarta.servlet.http.HttpSession;

/**
 * 后台站点管理里的"导出、导入"：按钮在站点列表的每一行上。
 * 导出是把这一行的站点全部数据下载成一个 zip 文件；导入是把这样一个文件传上来，导进这一行的站点：
 * 先传上来列出和站点的差异，确认时可以只导勾选的，也可以清空站点后整站导入。
 * 因为这个站点的数据和别的站点分得开（它的数据表、模板文件夹、静态文件夹都以域名命名），
 * 所以可以在当前账号能管到的任何一行上操作，不要求用那个站点的域名打开后台。
 */
@Controller
@RequestMapping("/admin/site/{siteId}/package")
@RequireMenu(SitePackageController.MENU)
public class SitePackageController {

    /** 归在站点管理菜单下 */
    static final String MENU = "site";

    private static final String REDIRECT_SITES = "redirect:/admin/site";
    /** 上传的包最大多少 */
    private static final int MAX_UPLOAD_MB = 2048;
    private static final String PENDING_ATTRIBUTE = SitePackageController.class.getName() + ".pending";
    /** 等着确认的包放在系统临时文件夹里，文件名这样开头 */
    private static final String TEMP_PREFIX = "cms-site-import-";
    /** 传上来以后一直没确认也没取消的包，放多久以后删掉 */
    private static final Duration STALE_AFTER = Duration.ofDays(1);
    private static final String NO_PENDING = "没有等着导入的整站包，请重新上传";
    private static final String GENERATE_HINT = "要让网站上看到，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次";

    /** 传上来等着确认的包：哪个站点、放在哪个临时文件里、原来的文件名 */
    private record Pending(int siteId, Path file, String fileName) {
    }

    private final SitePackageService packageService;
    private final SiteMergeService mergeService;
    private final OperateLogService operateLog;

    public SitePackageController(SitePackageService packageService, SiteMergeService mergeService,
            OperateLogService operateLog) {
        this.packageService = packageService;
        this.mergeService = mergeService;
        this.operateLog = operateLog;
    }

    @GetMapping("/export")
    public Object exportSite(@PathVariable int siteId, RedirectAttributes redirect) {
        Path zip;
        String fileName;
        try {
            zip = packageService.exportSite(siteId);
            fileName = packageService.fileName(siteId);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_SITES;
        }
        try {
            long size = Files.size(zip);
            operateLog.record(MENU, "导出整站数据", fileName);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(fileName).build().toString())
                    .contentLength(size)
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(new InputStreamResource(deletingStream(zip)));
        } catch (IOException e) {
            StringUtils.deleteQuietly(zip);
            redirect.addFlashAttribute("error", "生成导出文件失败，请重试");
            return REDIRECT_SITES;
        }
    }

    /** 上传：先读一遍、比一遍，包有问题这里就报出来；没问题记在登录会话上，去确认页 */
    @PostMapping("/import")
    public String upload(@PathVariable int siteId, @RequestParam(required = false) MultipartFile file,
            HttpSession session, RedirectAttributes redirect) {
        discard(session);
        deleteStale();
        Path temp = null;
        try {
            if (file == null || file.isEmpty()) {
                throw new BusinessException("请选择要导入的 zip 文件");
            }
            if (file.getSize() > MAX_UPLOAD_MB * 1024L * 1024) {
                throw new BusinessException("文件不能超过 " + MAX_UPLOAD_MB + "MB");
            }
            temp = Files.createTempFile(TEMP_PREFIX, ".zip");
            file.transferTo(temp);
            mergeService.plan(siteId, mergeService.read(temp));
            session.setAttribute(PENDING_ATTRIBUTE, new Pending(siteId, temp, file.getOriginalFilename()));
            temp = null;
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_SITES;
        } catch (IOException e) {
            redirect.addFlashAttribute("error", "读取上传的文件失败，请重试");
            return REDIRECT_SITES;
        } finally {
            StringUtils.deleteQuietly(temp);
        }
        return "redirect:/admin/site/" + siteId + "/package/import";
    }

    /** 确认页：包和站点的差异清单 */
    @GetMapping("/import")
    public String importPage(@PathVariable int siteId, HttpSession session, Model model,
            RedirectAttributes redirect) {
        Pending pending = pending(session, siteId);
        if (pending == null) {
            return REDIRECT_SITES;
        }
        try {
            model.addAttribute("plan", mergeService.plan(siteId, mergeService.read(pending.file())));
            model.addAttribute("site", packageService.requireSite(siteId));
            model.addAttribute("fileName", pending.fileName());
        } catch (BusinessException e) {
            discard(session);
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_SITES;
        }
        return "admin/site/import";
    }

    /** 只导勾选的 */
    @PostMapping("/import/confirm")
    public String confirm(@PathVariable int siteId,
            @RequestParam(required = false) List<String> settings,
            @RequestParam(required = false) List<String> categories,
            @RequestParam(required = false) List<String> templates,
            @RequestParam(required = false) List<String> themeFiles,
            @RequestParam(required = false) List<String> uploads,
            @RequestParam(required = false) List<String> contents,
            @RequestParam(defaultValue = "false") boolean links,
            HttpSession session, RedirectAttributes redirect) {
        Pending pending = pending(session, siteId);
        if (pending == null) {
            redirect.addFlashAttribute("error", NO_PENDING);
            return REDIRECT_SITES;
        }
        try {
            SiteMergeService.Result result = mergeService.apply(siteId, mergeService.read(pending.file()),
                    new SiteImportPlan.Selection(settings, categories, templates, themeFiles, uploads, contents,
                            links));
            String summary = "站点设置 " + result.settings() + " 项，栏目 " + result.categories() + " 个，文件 "
                    + result.files() + " 个，替换了 " + result.contents() + " 个栏目的内容"
                    + (result.links() ? "，替换了友情链接" : "");
            operateLog.record(MENU, "导入整站数据（只导不一样的）", pending.fileName() + "，" + summary);
            redirect.addFlashAttribute("message", "导入好了：" + summary + "。" + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } finally {
            discard(session);
        }
        return REDIRECT_SITES;
    }

    /** 清空站点后整站导入 */
    @PostMapping("/import/replace")
    public String replace(@PathVariable int siteId, HttpSession session, RedirectAttributes redirect) {
        Pending pending = pending(session, siteId);
        if (pending == null) {
            redirect.addFlashAttribute("error", NO_PENDING);
            return REDIRECT_SITES;
        }
        try {
            int count = packageService.importSite(siteId, pending.file());
            operateLog.record(MENU, "导入整站数据（清空后整站导入）",
                    pending.fileName() + "，建了 " + count + " 个栏目");
            redirect.addFlashAttribute("message", "导入好了，站点原有的内容已经换成包里的：建了 " + count
                    + " 个栏目，内容、上传的文件和样式也放好了。" + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } finally {
            discard(session);
        }
        return REDIRECT_SITES;
    }

    @PostMapping("/import/cancel")
    public String cancel(HttpSession session) {
        discard(session);
        return REDIRECT_SITES;
    }

    /** 等着确认的包，得是这个站点的 */
    private Pending pending(HttpSession session, int siteId) {
        Object value = session.getAttribute(PENDING_ATTRIBUTE);
        if (!(value instanceof Pending pending) || pending.siteId() != siteId
                || !Files.isRegularFile(pending.file())) {
            discard(session);
            return null;
        }
        return pending;
    }

    /** 丢掉等着确认的包，临时文件一起删 */
    private void discard(HttpSession session) {
        Object value = session.getAttribute(PENDING_ATTRIBUTE);
        session.removeAttribute(PENDING_ATTRIBUTE);
        if (value instanceof Pending pending) {
            StringUtils.deleteQuietly(pending.file());
        }
    }

    /** 删掉以前传上来、一直没确认也没取消的包（比如传完直接关了浏览器） */
    private void deleteStale() {
        Path folder = Path.of(System.getProperty("java.io.tmpdir"));
        Instant before = Instant.now().minus(STALE_AFTER);
        try (Stream<Path> files = Files.list(folder)) {
            files.filter(file -> file.getFileName().toString().startsWith(TEMP_PREFIX))
                    .filter(file -> {
                        try {
                            return Files.getLastModifiedTime(file).toInstant().isBefore(before);
                        } catch (IOException e) {
                            return false;
                        }
                    })
                    .forEach(StringUtils::deleteQuietly);
        } catch (IOException e) {
            // 临时文件夹读不了就算了，不影响这次上传
        }
    }

    /** 下载完关掉的时候顺带把临时文件删掉 */
    private InputStream deletingStream(Path path) throws IOException {
        InputStream in = Files.newInputStream(path);
        return new FilterInputStream(in) {
            @Override
            public void close() throws IOException {
                try {
                    super.close();
                } finally {
                    StringUtils.deleteQuietly(path);
                }
            }
        };
    }
}
