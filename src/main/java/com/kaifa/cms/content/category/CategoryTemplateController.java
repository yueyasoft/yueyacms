package com.kaifa.cms.content.category;

import java.util.List;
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
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.TemplateEditPage;
import com.kaifa.cms.template.TemplateService;

/**
 * 在栏目管理里改某个栏目正在用的列表模板、内容模板；单页栏目只有一个单页模板。
 * 这里只改文件的内容；要换一个模板用，在栏目的「编辑」里选。几个栏目共用的模板，页面上写明是哪几个。
 */
@Controller
@RequestMapping("/admin/category/{categoryId}/template/{kind}")
@RequireMenu(TemplateService.REQUIRED_MENU)
public class CategoryTemplateController {

    private static final String REDIRECT_CATEGORIES = "redirect:/admin/category";
    private static final String BACK_URL = "/admin/category";
    private static final String SINGLE_PAGE_DETAIL_MESSAGE = "单页栏目只有一个单页模板，没有内容模板";
    private static final Map<String, String> KIND_LABELS = Map.of(
            SiteTemplateStore.LIST, "列表模板",
            SiteTemplateStore.DETAIL, "内容模板");

    private final CategoryService categoryService;
    private final CategoryTemplates templates;
    private final TemplateEditPage editPage;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public CategoryTemplateController(CategoryService categoryService, CategoryTemplates templates,
            TemplateEditPage editPage, CurrentSite currentSite, OperateLogService operateLog) {
        this.categoryService = categoryService;
        this.templates = templates;
        this.editPage = editPage;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String form(@PathVariable int categoryId, @PathVariable String kind, Model model,
            RedirectAttributes redirect) {
        Category category = find(categoryId, kind);
        if (category == null) {
            return missing(redirect);
        }
        if (categoryService.isSinglePage(category) && SiteTemplateStore.DETAIL.equals(kind)) {
            redirect.addFlashAttribute("error", SINGLE_PAGE_DETAIL_MESSAGE);
            return REDIRECT_CATEGORIES;
        }
        String file;
        try {
            file = categoryService.templateFile(category, kind);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_CATEGORIES;
        }
        addUsedNote(model, file);
        return editPage.show(model, place(category, kind), file);
    }

    /** 保存后直接回栏目管理，不停在模板页 */
    @PostMapping
    public String save(@PathVariable int categoryId, @PathVariable String kind,
            @RequestParam(defaultValue = "") String content, Model model, RedirectAttributes redirect) {
        Category category = find(categoryId, kind);
        if (category == null) {
            return missing(redirect);
        }
        if (categoryService.isSinglePage(category) && SiteTemplateStore.DETAIL.equals(kind)) {
            redirect.addFlashAttribute("error", SINGLE_PAGE_DETAIL_MESSAGE);
            return REDIRECT_CATEGORIES;
        }
        String file;
        try {
            file = categoryService.templateFile(category, kind);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_CATEGORIES;
        }
        addUsedNote(model, file);
        String errorView = editPage.save(model, place(category, kind), file, content);
        if (errorView != null) {
            return errorView;
        }
        operateLog.record(CategoryController.MENU, "修改" + label(category, kind), category.getName() + "（" + file + "）");
        redirect.addFlashAttribute("message", "模板已保存。要让网站上跟着变，请到「生成静态」点这个栏目的"
                + (SiteTemplateStore.DETAIL.equals(kind) ? "「生成内容页」" : "「生成栏目页」"));
        return REDIRECT_CATEGORIES;
    }

    /** 修改页上写明哪些栏目在用这个模板（file 带站点文件夹），几个栏目共用时提醒会一起变 */
    private void addUsedNote(Model model, String file) {
        List<Category> users = templates.usedBy(currentSite.getId(), file.substring(file.indexOf('/') + 1));
        if (users.size() > 1) {
            model.addAttribute("fileNote", "这个模板有几个栏目在用：" + templates.names(users) + "。改了它，这几个栏目一起变");
        }
    }

    /** 当前站点里的这个栏目；栏目不存在、或者 kind 不是列表模板和内容模板，返回 null */
    private Category find(int categoryId, String kind) {
        return KIND_LABELS.containsKey(kind) ? categoryService.find(currentSite.getId(), categoryId) : null;
    }

    private TemplateEditPage.Place place(Category category, String kind) {
        return new TemplateEditPage.Place(category.getName() + "：" + label(category, kind), CategoryController.MENU,
                url(category.getId(), kind), BACK_URL);
    }

    /** 页面上叫它什么：单页栏目的列表模板就是它的单页模板 */
    private String label(Category category, String kind) {
        if (categoryService.isSinglePage(category) && SiteTemplateStore.LIST.equals(kind)) {
            return "单页模板";
        }
        return KIND_LABELS.get(kind);
    }

    private String url(int categoryId, String kind) {
        return "/admin/category/" + categoryId + "/template/" + kind;
    }

    private String missing(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
        return REDIRECT_CATEGORIES;
    }
}
