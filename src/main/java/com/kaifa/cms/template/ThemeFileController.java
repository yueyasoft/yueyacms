package com.kaifa.cms.template;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台"样式文件"页面：列出当前站点样式文件夹里的全部文件（样式、脚本、图片、字体），
 * 上传、删除模板要用的图片和字体（logo、横幅、图标……）。
 * 入口在「模板管理」页面下面的"公用模板"那一块，和改模板要的权限一样。
 */
@Controller
@RequestMapping("/admin/theme-file")
@RequireMenu(TemplateService.REQUIRED_MENU)
public class ThemeFileController {

    /** 页面归在模板管理下面：左侧高亮它，操作记录也记在它名下 */
    private static final String MENU = TemplateService.REQUIRED_MENU;
    private static final String LIST_VIEW = "admin/theme/list";
    private static final String REDIRECT_LIST = "redirect:/admin/theme-file";

    private final ThemeFileService themeFiles;
    private final SharedTemplateService sharedTemplates;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public ThemeFileController(ThemeFileService themeFiles, SharedTemplateService sharedTemplates,
            CurrentSite currentSite, OperateLogService operateLog) {
        this.themeFiles = themeFiles;
        this.sharedTemplates = sharedTemplates;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("files", themeFiles.list(prefix()));
        return LIST_VIEW;
    }

    @PostMapping("/upload")
    public String upload(@RequestParam(required = false) MultipartFile file, RedirectAttributes redirect) {
        try {
            String url = themeFiles.upload(prefix(), file);
            operateLog.record(MENU, "上传样式文件", url);
            redirect.addFlashAttribute("message", "传好了，模板里这样引用它：${rc.contextPath}" + url);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/delete")
    public String delete(@RequestParam(defaultValue = "") String name, RedirectAttributes redirect) {
        try {
            themeFiles.delete(prefix(), name);
            operateLog.record(MENU, "删除样式文件", name);
            redirect.addFlashAttribute("message", "已删除 " + name);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    private String prefix() {
        return sharedTemplates.prefix(currentSite.getId());
    }
}
