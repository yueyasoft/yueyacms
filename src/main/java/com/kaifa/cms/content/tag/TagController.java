package com.kaifa.cms.content.tag;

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
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台标签管理页面：当前站点的标签列表、改名（改成已有的名字就是合并）、删除。
 * 新标签不在这里建，填写内容时在"标签"一栏里直接写就会自动建。
 */
@Controller
@RequestMapping("/admin/tag")
@RequireMenu(TagController.MENU)
public class TagController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "tag";
    /** 标签变了以后，内容页上显示的标签不会自己变，要提醒用户重新生成 */
    private static final String GENERATE_HINT = "要让网站上跟着变，请到「生成静态」点「生成标签」，页面上显示标签的内容页点「生成内容」";

    private final TagService tagService;
    private final StaticGenerator generator;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public TagController(TagService tagService, StaticGenerator generator, CurrentSite currentSite,
            OperateLogService operateLog) {
        this.tagService = tagService;
        this.generator = generator;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", tagService.page(currentSite.getId(), page));
        return "admin/tag/list";
    }

    @PostMapping("/{id}/rename")
    public String rename(@PathVariable long id, @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "1") int page, RedirectAttributes redirect) {
        try {
            Tag before = tagService.find(currentSite.getId(), id);
            String oldName = before == null ? "" : before.getName();
            Tag kept = tagService.rename(currentSite.getId(), id, name);
            boolean merged = !kept.getId().equals(id);
            operateLog.record(MENU, merged ? "合并标签" : "修改标签", oldName + " → " + kept.getName());
            if (merged) {
                // 这个标签并进了另一个，它自己的标签页不能再留着
                generator.removeTag(currentSite.getId(), id);
            }
            redirect.addFlashAttribute("message", (merged ? "已经有同名的标签，两个标签合并成了一个。" : "标签已保存。")
                    + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return back(page, redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirect) {
        try {
            Tag deleted = tagService.delete(currentSite.getId(), id);
            operateLog.record(MENU, "删除标签", deleted.getName());
            generator.removeTag(currentSite.getId(), id);
            redirect.addFlashAttribute("message", "标签已删除。" + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return back(page, redirect);
    }

    /** 做完回到原来那一页 */
    private String back(int page, RedirectAttributes redirect) {
        redirect.addAttribute("page", page);
        return "redirect:/admin/tag";
    }
}
