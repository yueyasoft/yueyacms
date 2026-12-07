package com.kaifa.cms.content.file;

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
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台附件管理页面：查看上传过的图片，删除没有内容在用的图片。
 */
@Controller
@RequestMapping("/admin/file")
@RequireMenu(FileController.MENU)
public class FileController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "file";

    private final FileService fileService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public FileController(FileService fileService, CurrentSite currentSite, OperateLogService operateLog) {
        this.fileService = fileService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", fileService.page(currentSite.getId(), page));
        return "admin/file/list";
    }

    /** 删完回到原来那一页 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirect) {
        try {
            UploadFile file = fileService.delete(currentSite.getId(), id);
            operateLog.record(MENU, "删除附件", file.getOriginalName() + "（" + file.getPath() + "）");
            redirect.addFlashAttribute("message", "附件已删除");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        redirect.addAttribute("page", page);
        return "redirect:/admin/file";
    }
}
