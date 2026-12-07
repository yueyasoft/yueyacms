package com.kaifa.cms.template;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryTemplates;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.content.type.CategoryTypeDefinition;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.template.SiteTemplateStore.CategoryTemplate;

/**
 * 后台「模板管理」：当前站点的栏目模板（列表模板、内容模板、单页模板）一览，能新建、改、复制、改名、删除，
 * 每个模板后面写着哪些栏目在用；下面是公用模板和模板图片的入口。栏目用哪个模板在栏目的「编辑」里选。
 */
@Controller
@RequestMapping("/admin/template")
@RequireMenu(TemplateService.REQUIRED_MENU)
public class TemplateManageController {

    private static final String MENU = TemplateService.REQUIRED_MENU;
    private static final String LIST_VIEW = "admin/template/list";
    private static final String BASE_URL = "/admin/template";
    private static final String REDIRECT_LIST = "redirect:" + BASE_URL;
    /** 新建模板时"种类"下拉框里内容模板的写法：detail:栏目类型代号 */
    private static final String DETAIL_OPTION_START = SiteTemplateStore.DETAIL + ":";

    private final CategoryTemplates templates;
    private final SharedTemplateService sharedTemplates;
    private final BuiltInCategoryTypes builtInTypes;
    private final TemplateEditPage editPage;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public TemplateManageController(CategoryTemplates templates, SharedTemplateService sharedTemplates,
            BuiltInCategoryTypes builtInTypes, TemplateEditPage editPage, CurrentSite currentSite,
            OperateLogService operateLog) {
        this.templates = templates;
        this.sharedTemplates = sharedTemplates;
        this.builtInTypes = builtInTypes;
        this.editPage = editPage;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    /** 列表里的一行：文件名、是哪种模板、哪些栏目在用（没有为空） */
    public record Row(String file, String kindLabel, String usedBy) {
    }

    @GetMapping
    public String list(Model model) {
        int siteId = currentSite.getId();
        List<Row> rows = new ArrayList<>();
        for (CategoryTemplate template : templates.all(prefix())) {
            rows.add(new Row(template.file(), kindLabel(template.kind(), template.typeCode()),
                    templates.names(templates.usedBy(siteId, template.file()))));
        }
        model.addAttribute("rows", rows);
        model.addAttribute("kindOptions", kindOptions());
        model.addAttribute("sharedFixed", SharedTemplateController.FIXED_LABELS);
        model.addAttribute("sharedCustom", sharedTemplates.customNames(siteId));
        return LIST_VIEW;
    }

    /** 新建一个栏目模板，内容照程序自带的默认模板，建好直接进修改页 */
    @PostMapping("/create")
    public String create(@RequestParam(defaultValue = "") String kind, @RequestParam(defaultValue = "") String name,
            RedirectAttributes redirect) {
        try {
            String typeCode = kind.startsWith(DETAIL_OPTION_START) ? kind.substring(DETAIL_OPTION_START.length()) : null;
            String realKind = typeCode == null ? kind : SiteTemplateStore.DETAIL;
            String file = templates.create(prefix(), realKind, typeCode, name);
            operateLog.record(MENU, "新建模板", file);
            redirect.addFlashAttribute("message", "模板已建好。到栏目的「编辑」里就能选它");
            return redirectEdit(file, redirect);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_LIST;
        }
    }

    @GetMapping("/edit")
    public String form(@RequestParam(defaultValue = "") String file, Model model, RedirectAttributes redirect) {
        CategoryTemplate template = templates.find(prefix(), file);
        if (template == null) {
            return missing(redirect);
        }
        addUsedNote(model, file);
        return editPage.show(model, place(template), prefix() + "/" + file);
    }

    /** 保存后留在修改页，方便接着改 */
    @PostMapping("/edit")
    public String save(@RequestParam(defaultValue = "") String file, @RequestParam(defaultValue = "") String content,
            Model model, RedirectAttributes redirect) {
        CategoryTemplate template = templates.find(prefix(), file);
        if (template == null) {
            return missing(redirect);
        }
        addUsedNote(model, file);
        String errorView = editPage.save(model, place(template), prefix() + "/" + file, content);
        if (errorView != null) {
            return errorView;
        }
        operateLog.record(MENU, "修改模板", file);
        redirect.addFlashAttribute("message", "模板已保存。要让网站上跟着变，请到「生成静态」把用它的栏目重新生成"
                + (SiteTemplateStore.DETAIL.equals(template.kind()) ? "（点「生成内容」）" : "（点「生成栏目」）"));
        return redirectEdit(file, redirect);
    }

    @PostMapping("/copy")
    public String copy(@RequestParam(defaultValue = "") String file, @RequestParam(defaultValue = "") String newName,
            RedirectAttributes redirect) {
        try {
            String copy = templates.copy(prefix(), file, newName);
            operateLog.record(MENU, "复制模板", file + " → " + copy);
            redirect.addFlashAttribute("message", "已复制成 " + copy + "。到栏目的「编辑」里就能选它");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/rename")
    public String rename(@RequestParam(defaultValue = "") String file, @RequestParam(defaultValue = "") String newName,
            RedirectAttributes redirect) {
        try {
            String renamed = templates.rename(currentSite.getId(), prefix(), file, newName);
            operateLog.record(MENU, "模板改名", file + " → " + renamed);
            redirect.addFlashAttribute("message", "已改名为 " + renamed + "，用它的栏目也跟着换好了");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/delete")
    public String delete(@RequestParam(defaultValue = "") String file, RedirectAttributes redirect) {
        try {
            templates.delete(currentSite.getId(), prefix(), file);
            operateLog.record(MENU, "删除模板", file);
            redirect.addFlashAttribute("message", "模板已删除");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    /** 几个栏目共用一个模板时，修改页上写明是哪些，免得以为只改了一个栏目 */
    private void addUsedNote(Model model, String file) {
        List<Category> users = templates.usedBy(currentSite.getId(), file);
        model.addAttribute("fileNote", users.isEmpty() ? "现在没有栏目用这个模板"
                : "用这个模板的栏目：" + templates.names(users) + (users.size() > 1 ? "。改了它，这几个栏目一起变" : ""));
    }

    /** 新建模板时能选的种类：值 → 显示的名字。内容模板每个能发内容的栏目类型各一种 */
    private Map<String, String> kindOptions() {
        Map<String, String> options = new LinkedHashMap<>();
        options.put(SiteTemplateStore.LIST, kindLabel(SiteTemplateStore.LIST, null));
        for (CategoryTypeDefinition type : builtInTypes.all().values()) {
            if (!builtInTypes.isSinglePage(type.getCode())) {
                options.put(DETAIL_OPTION_START + type.getCode(), kindLabel(SiteTemplateStore.DETAIL, type.getCode()));
            }
        }
        options.put(SiteTemplateStore.PAGE, kindLabel(SiteTemplateStore.PAGE, null));
        return options;
    }

    private String kindLabel(String kind, String typeCode) {
        if (SiteTemplateStore.DETAIL.equals(kind)) {
            CategoryTypeDefinition type = builtInTypes.find(typeCode);
            return "内容模板（" + (type == null ? typeCode : type.getName()) + "）";
        }
        return SiteTemplateStore.PAGE.equals(kind) ? "单页模板" : "列表模板";
    }

    private TemplateEditPage.Place place(CategoryTemplate template) {
        String url = BASE_URL + "/edit?file=" + template.file();
        return new TemplateEditPage.Place("模板管理：" + kindLabel(template.kind(), template.typeCode()) + " "
                + template.name(), MENU, url, BASE_URL);
    }

    private String redirectEdit(String file, RedirectAttributes redirect) {
        redirect.addAttribute("file", file);
        return "redirect:" + BASE_URL + "/edit";
    }

    private String prefix() {
        return sharedTemplates.prefix(currentSite.getId());
    }

    private String missing(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "这个模板不存在，可能已被删除");
        return REDIRECT_LIST;
    }
}
