package com.kaifa.cms.categorypack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.AdminAuthInterceptor;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.admin.menu.AdminMenu;
import com.kaifa.cms.admin.menu.MenuService;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.type.CategoryTypeDefinition;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.template.TemplateService;

import jakarta.servlet.http.HttpSession;

/**
 * 栏目管理里的"导出栏目""导入栏目"：在当前站点上操作。
 * 导出是勾几个栏目（和要带的样式文件）下载成一个 zip；导入分两步：先传上来看清单，确认以后才写进站点。
 * 传上来的包在确认前放在临时文件里，记在登录会话上，一个人同时只有一个等着确认的包。
 * 包里有模板，所以除了栏目管理，还要有模板管理的权限。
 */
@Controller
@RequestMapping("/admin/category/package")
@RequireMenu(CategoryPackageController.MENU)
public class CategoryPackageController {

    static final String MENU = "category";

    private static final String BASE_URL = "/admin/category/package";
    private static final String REDIRECT_LIST = "redirect:/admin/category";
    private static final String REDIRECT_IMPORT = "redirect:" + BASE_URL + "/import";
    private static final String PENDING_ATTRIBUTE = CategoryPackageController.class.getName() + ".pending";
    private static final int MAX_UPLOAD_MB = 200;
    /** 等着确认的包放在系统临时文件夹里，文件名这样开头 */
    private static final String TEMP_PREFIX = "cms-category-import-";
    /** 传上来以后一直没确认也没取消的包，放多久以后删掉 */
    private static final Duration STALE_AFTER = Duration.ofDays(1);
    private static final String NO_TEMPLATE_RIGHT = "栏目包里有模板，要有「模板管理」的权限才能导入导出";
    private static final String GENERATE_HINT = "要让网站上跟着变，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次";

    /** 传上来等着确认的包：哪个站点、放在哪个临时文件里、原来的文件名 */
    private record Pending(int siteId, Path file, String fileName) {
    }

    private final CategoryPackageService packageService;
    private final CategoryService categoryService;
    private final CategoryTypeService typeService;
    private final MenuService menuService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;
    private final StaticGenerator generator;

    public CategoryPackageController(CategoryPackageService packageService, CategoryService categoryService,
            CategoryTypeService typeService, MenuService menuService, CurrentSite currentSite,
            OperateLogService operateLog, StaticGenerator generator) {
        this.packageService = packageService;
        this.categoryService = categoryService;
        this.typeService = typeService;
        this.menuService = menuService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
        this.generator = generator;
    }

    @GetMapping("/export")
    public String exportForm(@RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            Model model, RedirectAttributes redirect) {
        if (!canEditTemplate(menus)) {
            redirect.addFlashAttribute("error", NO_TEMPLATE_RIGHT);
            return REDIRECT_LIST;
        }
        int siteId = currentSite.getId();
        model.addAttribute("categories", categoryService.list(siteId));
        model.addAttribute("typeNames", typeNames());
        model.addAttribute("themeFiles", packageService.themeFiles(siteId));
        return "admin/category/export";
    }

    @PostMapping("/export")
    public Object export(@RequestParam(required = false) List<Integer> ids,
            @RequestParam(required = false) List<String> themeFiles,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            RedirectAttributes redirect) {
        if (!canEditTemplate(menus)) {
            redirect.addFlashAttribute("error", NO_TEMPLATE_RIGHT);
            return REDIRECT_LIST;
        }
        int siteId = currentSite.getId();
        Path zip = null;
        try {
            zip = packageService.export(siteId, ids, themeFiles);
            byte[] data = Files.readAllBytes(zip);
            String fileName = packageService.fileName(siteId);
            operateLog.record(MENU, "导出栏目", fileName + "，" + ids.size() + " 个栏目");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(fileName).build().toString())
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(data);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:" + BASE_URL + "/export";
        } catch (IOException e) {
            redirect.addFlashAttribute("error", "生成导出文件失败，请重试");
            return "redirect:" + BASE_URL + "/export";
        } finally {
            StringUtils.deleteQuietly(zip);
        }
    }

    /** 没有等着确认的包时是上传的地方；有的话列出清单让人确认 */
    @GetMapping("/import")
    public String importPage(@RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            HttpSession session, Model model, RedirectAttributes redirect) {
        if (!canEditTemplate(menus)) {
            redirect.addFlashAttribute("error", NO_TEMPLATE_RIGHT);
            return REDIRECT_LIST;
        }
        Pending pending = pending(session);
        if (pending != null) {
            try {
                model.addAttribute("plan", packageService.plan(pending.siteId(),
                        packageService.read(pending.file())));
                model.addAttribute("fileName", pending.fileName());
            } catch (BusinessException e) {
                // 站点那边变了（比如刚有人删了模板），包对不上了：丢掉这个包，让人重新传
                discard(session);
                model.addAttribute("error", e.getMessage());
            }
        }
        return "admin/category/import";
    }

    @PostMapping("/import/upload")
    public String upload(@RequestParam(required = false) MultipartFile file,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            HttpSession session, RedirectAttributes redirect) {
        if (!canEditTemplate(menus)) {
            redirect.addFlashAttribute("error", NO_TEMPLATE_RIGHT);
            return REDIRECT_LIST;
        }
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
            int siteId = currentSite.getId();
            // 先读一遍、比对一遍，包有问题这里就报出来，不进确认那一步
            packageService.plan(siteId, packageService.read(temp));
            session.setAttribute(PENDING_ATTRIBUTE, new Pending(siteId, temp, file.getOriginalFilename()));
            temp = null;
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            redirect.addFlashAttribute("error", "上传失败，请重试");
        } finally {
            StringUtils.deleteQuietly(temp);
        }
        return REDIRECT_IMPORT;
    }

    @PostMapping("/import/confirm")
    public String confirm(@RequestParam(required = false) List<String> overwriteCodes,
            @RequestParam(required = false) List<String> overwriteFiles,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            HttpSession session, RedirectAttributes redirect) {
        if (!canEditTemplate(menus)) {
            redirect.addFlashAttribute("error", NO_TEMPLATE_RIGHT);
            return REDIRECT_LIST;
        }
        Pending pending = pending(session);
        if (pending == null || pending.siteId() != currentSite.getId()) {
            discard(session);
            redirect.addFlashAttribute("error", "没有等着导入的栏目包，请重新上传");
            return REDIRECT_IMPORT;
        }
        CategoryPackageService.Result result;
        try {
            result = packageService.apply(pending.siteId(), packageService.read(pending.file()),
                    new HashSet<>(overwriteCodes == null ? List.of() : overwriteCodes),
                    new HashSet<>(overwriteFiles == null ? List.of() : overwriteFiles));
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_IMPORT;
        } finally {
            discard(session);
        }
        for (Category hidden : result.hidden()) {
            generator.removeCategory(hidden);
        }
        String summary = "新建 " + result.created() + " 个栏目，更新 " + result.updated() + " 个，跳过 "
                + result.skipped() + " 个，放进 " + result.filesWritten() + " 个文件";
        operateLog.record(MENU, "导入栏目", pending.fileName() + "，" + summary);
        if (!result.errors().isEmpty()) {
            redirect.addFlashAttribute("error", String.join("；", result.errors()));
        }
        redirect.addFlashAttribute("message", "栏目包导入好了：" + summary + "。" + GENERATE_HINT);
        return REDIRECT_LIST;
    }

    @PostMapping("/import/cancel")
    public String cancel(HttpSession session) {
        discard(session);
        return REDIRECT_IMPORT;
    }

    private Pending pending(HttpSession session) {
        Object value = session.getAttribute(PENDING_ATTRIBUTE);
        if (!(value instanceof Pending pending)) {
            return null;
        }
        if (!Files.isRegularFile(pending.file())) {
            session.removeAttribute(PENDING_ATTRIBUTE);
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

    private boolean canEditTemplate(List<AdminMenu> menus) {
        return menuService.findVisibleMenu(menus, TemplateService.REQUIRED_MENU) != null;
    }

    /** 栏目类型的代号 → 名字 */
    private Map<String, String> typeNames() {
        Map<String, String> names = new HashMap<>();
        for (CategoryTypeDefinition type : typeService.types()) {
            names.put(type.getCode(), type.getName());
        }
        return names;
    }
}
