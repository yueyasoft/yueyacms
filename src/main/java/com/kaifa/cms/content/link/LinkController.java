package com.kaifa.cms.content.link;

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
 * 后台友情链接页面：当前站点的友情链接列表、新增、修改、删除。
 * 友情链接显示在首页上（由首页模板引入友情链接模板），所以改了以后要重新生成首页。
 */
@Controller
@RequestMapping("/admin/link")
@RequireMenu(LinkController.MENU)
public class LinkController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "link";
    private static final String REDIRECT_LIST = "redirect:/admin/link";
    private static final String GENERATE_HINT = "要让网站上跟着变，请到「生成静态」点「生成首页」";

    private final LinkService linkService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public LinkController(LinkService linkService, CurrentSite currentSite, OperateLogService operateLog) {
        this.linkService = linkService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("links", linkService.all(currentSite.getId()));
        return "admin/link/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        return form(new Link(), model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable long id, Model model, RedirectAttributes redirect) {
        Link link = linkService.find(currentSite.getId(), id);
        if (link == null) {
            redirect.addFlashAttribute("error", "这条友情链接不存在，可能已被删除");
            return REDIRECT_LIST;
        }
        return form(link, model);
    }

    /** 填错了留在表单页，已经填的不丢 */
    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id, @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String url, @RequestParam(defaultValue = "") String sort,
            @RequestParam(defaultValue = "false") boolean visible, Model model, RedirectAttributes redirect) {
        Link link = new Link();
        link.setId(id);
        link.setName(name);
        link.setUrl(url);
        link.setVisible(visible);
        try {
            link.setSort(sortNumber(sort));
            linkService.save(currentSite.getId(), link);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return form(link, model);
        }
        operateLog.record(MENU, id == null ? "新增友情链接" : "修改友情链接", describe(link));
        redirect.addFlashAttribute("message", "友情链接已保存。" + GENERATE_HINT);
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        try {
            Link deleted = linkService.delete(currentSite.getId(), id);
            operateLog.record(MENU, "删除友情链接", describe(deleted));
            redirect.addFlashAttribute("message", "友情链接已删除。" + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    private String form(Link link, Model model) {
        model.addAttribute("link", link);
        return "admin/link/form";
    }

    private int sortNumber(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("排序要填数字");
        }
    }

    private String describe(Link link) {
        return link.getName() + "（" + link.getUrl() + "）";
    }
}
