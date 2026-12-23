package com.kaifa.cms.content.category;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.AdminAuthInterceptor;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.admin.menu.AdminMenu;
import com.kaifa.cms.admin.menu.MenuService;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.content.type.CategoryTypeDefinition;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.template.SharedTemplateService;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.TemplateService;

/**
 * 后台栏目管理页面：当前站点的栏目列表、新增（必须选一个栏目类型，发内容的页面就按这个类型定下来）、修改、删除。
 * 栏目类型建好后不能换。有模板管理权限的人，在表单里还能选栏目用哪个模板（见 CategoryTemplates）。
 * 单页栏目不发内容，只有一个单页模板。改栏目模板的页面在 CategoryTemplateController。
 */
@Controller
@RequestMapping("/admin/category")
@RequireMenu(CategoryController.MENU)
public class CategoryController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "category";

    private static final String LIST_VIEW = "admin/category/list";
    private static final String FORM_VIEW = "admin/category/form";
    /** 只有表单本身，没有外框：栏目列表的弹层里打开新增、修改时用 */
    private static final String FORM_BODY_VIEW = "admin/category/form-body";
    private static final String REDIRECT_LIST = "redirect:/admin/category";
    /** 栏目变了以后，网站上已经生成好的页面（包括各页的导航）不会自己变，要提醒用户重新生成 */
    private static final String GENERATE_HINT = "要让网站上跟着变，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次";

    private final CategoryService categoryService;
    private final CategoryTypeService typeService;
    private final StaticGenerator generator;
    private final MenuService menuService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;
    private final SharedTemplateService sharedTemplates;
    private final CategoryTemplates templates;

    public CategoryController(CategoryService categoryService, CategoryTypeService typeService,
            StaticGenerator generator, MenuService menuService, CurrentSite currentSite,
            OperateLogService operateLog, SharedTemplateService sharedTemplates, CategoryTemplates templates) {
        this.sharedTemplates = sharedTemplates;
        this.templates = templates;
        this.categoryService = categoryService;
        this.typeService = typeService;
        this.generator = generator;
        this.menuService = menuService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus, Model model) {
        List<Category> categories = categoryService.list(currentSite.getId());
        // 列表上的搜索和翻页只在显示时起作用；站点有没有栏目还是看全部栏目
        List<Category> matched = filterByKeyword(categories, keyword);
        int pageSize = size == 20 || size == 50 ? size : 10;
        int validPage = PageResult.clampPage(page, pageSize, matched.size());
        int from = Math.min(PageResult.offset(validPage, pageSize), matched.size());
        int to = Math.min(from + pageSize, matched.size());
        List<Category> shown = List.copyOf(matched.subList(from, to));
        model.addAttribute("page", new PageResult<>(shown, validPage, pageSize, matched.size()));
        model.addAttribute("keyword", keyword.trim());
        model.addAttribute("typeNames", typeNames());
        // 栏目包里有模板：有改模板权限的人，列表上才显示"导入栏目""导出栏目"
        model.addAttribute("canEditTemplate", canEditTemplate(menus));
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            Model model) {
        return form(new Category(), model, keyword, page, size, canEditTemplate(menus));
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable int id,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            Model model, RedirectAttributes redirect) {
        Category category = categoryService.find(currentSite.getId(), id);
        if (category == null) {
            redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
            return REDIRECT_LIST;
        }
        return form(category, model, keyword, page, size, canEditTemplate(menus));
    }

    /** 只有表单、没有外框的那一段：栏目列表的弹层里打开新增、修改时用。没有编号是新增 */
    @GetMapping("/form")
    public String formFragment(@RequestParam(required = false) Integer id,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            Model model, RedirectAttributes redirect) {
        Category category = new Category();
        if (id != null) {
            category = categoryService.find(currentSite.getId(), id);
            if (category == null) {
                redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
                return REDIRECT_LIST;
            }
        }
        model.addAttribute("fragment", true);
        return form(category, model, keyword, page, size, canEditTemplate(menus));
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String code,
            @RequestParam(defaultValue = "") String title,
            @RequestParam(defaultValue = "") String keywords,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "0") int sort,
            @RequestParam(defaultValue = "false") boolean visible,
            @RequestParam(defaultValue = "" + Category.DEFAULT_PAGE_SIZE) int pageSize,
            @RequestParam(defaultValue = "") String typeCode,
            @RequestParam(defaultValue = "0") int parentId,
            @RequestParam(defaultValue = "0") int sourceCategoryId,
            @RequestParam(required = false) String listTemplate,
            @RequestParam(required = false) String detailTemplate,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestHeader(value = "X-Dialog", required = false) String dialog,
            @RequestAttribute(AdminAuthInterceptor.MENUS_ATTRIBUTE) List<AdminMenu> menus,
            Model model, RedirectAttributes redirect) {
        Category category = new Category();
        category.setId(id);
        category.setSiteId(currentSite.getId());
        category.setName(name);
        category.setCode(code);
        category.setTitle(title);
        category.setKeywords(keywords);
        category.setDescription(description);
        category.setSort(sort);
        category.setVisible(visible);
        category.setPageSize(pageSize);
        // 上级栏目只在新建时选，建好后不能换
        category.setParentId(id == null ? Math.max(0, parentId) : 0);
        // 专题栏目调用哪个栏目的内容；别的类型的栏目交上来也不认（保存时记成 0）
        category.setSourceCategoryId(Math.max(0, sourceCategoryId));
        // 没有模板管理权限的人表单里没有选模板这一项，交上来的也不认：新建时单独建一套，修改时不动
        boolean canPick = canEditTemplate(menus);
        category.setListTemplate(canPick ? listTemplate : null);
        category.setDetailTemplate(canPick ? detailTemplate : null);
        Category before = id == null ? null : categoryService.find(category.getSiteId(), id);
        try {
            if (id == null) {
                typeService.createCategory(category, typeCode);
            } else {
                categoryService.save(category);
            }
        } catch (BusinessException e) {
            // 新增到一半失败时编号可能已经填上，恢复成提交时的样子，表单才会仍然按"新增"显示
            category.setId(id);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("chosenType", typeCode);
            // 弹层里提交的，只回表单那一段，放回弹层里接着改
            model.addAttribute("fragment", dialog != null);
            return form(category, model, keyword, page, size, canPick);
        }
        operateLog.record(MENU, id == null ? "新增栏目" : "修改栏目", describe(category));
        // 改了英文代号（网址变了）：原来网址下的静态页面不能再留着
        Category after = categoryService.find(category.getSiteId(), category.getId());
        if (before != null && after != null && !before.getPath().equals(after.getPath())) {
            generator.removeCategory(category.getSiteId(), before.getPath());
        }
        redirect.addFlashAttribute("message", (id == null ? "栏目已建好，可以直接去发内容。" : "栏目已保存。")
                + GENERATE_HINT);
        // 回到列表时保持原来的搜索条件和页码
        redirect.addAttribute("keyword", keyword);
        redirect.addAttribute("page", page);
        redirect.addAttribute("size", size);
        return REDIRECT_LIST;
    }

    /** 列表里的导航显示开关：只管导航里有没有这个栏目，改了以后导航要重新生成 */
    @PostMapping("/{id}/visible")
    public String toggleVisible(@PathVariable int id,
            @RequestParam(defaultValue = "false") boolean visible,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            RedirectAttributes redirect) {
        Category category = categoryService.setVisible(currentSite.getId(), id, visible);
        if (category == null) {
            redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
        } else {
            operateLog.record(MENU, visible ? "栏目设为导航显示" : "栏目设为导航不显示", describe(category));
            redirect.addFlashAttribute("message",
                    (visible ? "已设为导航显示。" : "已设为导航不显示。") + GENERATE_HINT);
        }
        // 回到列表时保持原来的搜索条件和页码
        redirect.addAttribute("keyword", keyword);
        redirect.addAttribute("page", page);
        redirect.addAttribute("size", size);
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes redirect) {
        try {
            Category deleted = categoryService.delete(currentSite.getId(), id);
            operateLog.record(MENU, "删除栏目", describe(deleted));
            generator.removeCategory(deleted);
            redirect.addFlashAttribute("message", "栏目已删除。" + GENERATE_HINT);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    /** 写进操作日志的栏目说明：名称（英文代号） */
    private String describe(Category category) {
        return category.getName() + "（" + category.getCode() + "）";
    }

    /** 有没有模板管理的权限：有的话列表里能改模板，表单里能选模板 */
    private boolean canEditTemplate(List<AdminMenu> menus) {
        return menuService.findVisibleMenu(menus, TemplateService.REQUIRED_MENU) != null;
    }

    /**
     * keyword、page、size 是列表那边的搜索条件和页码，保存后要带着回到列表。
     * canPickTemplate 为真时表单里多两个选模板的下拉框：列表模板（单页栏目是单页模板）和内容模板。
     */
    private String form(Category category, Model model, String keyword, int page, int size,
            boolean canPickTemplate) {
        model.addAttribute("canPickTemplate", canPickTemplate);
        if (canPickTemplate) {
            addTemplateOptions(category, model);
        }
        model.addAttribute("category", category);
        model.addAttribute("keyword", keyword);
        model.addAttribute("page", page);
        model.addAttribute("size", size);
        // 专题栏目要选调用哪个栏目的内容：能发内容的栏目都能选（单页、专题不行）
        model.addAttribute("sourceOptions", categoryService.list(currentSite.getId()).stream()
                .filter(item -> !categoryService.isSinglePage(item) && !categoryService.isSpecial(item)).toList());
        model.addAttribute("specialTypeCode", BuiltInCategoryTypes.SPECIAL_CODE);
        if (category.getId() == null) {
            // 新建时可以选上级栏目：只有不是单页、不是专题的大栏目能当上级
            model.addAttribute("parentOptions", categoryService.list(currentSite.getId()).stream()
                    .filter(item -> !item.isChild() && !categoryService.isSinglePage(item)
                            && !categoryService.isSpecial(item)).toList());
            // 新建栏目时要选栏目类型；保存出错重新显示表单时，刚才选的那个保持选中
            model.addAttribute("types", typeService.types());
            if (!model.containsAttribute("chosenType")) {
                model.addAttribute("chosenType", typeService.defaultCode());
            }
        } else {
            // 修改栏目时只把类型显示出来，不能换
            Category saved = categoryService.find(currentSite.getId(), category.getId());
            String typeName = saved == null ? null : typeService.typeName(saved.getTypeCode());
            model.addAttribute("special", saved != null && categoryService.isSpecial(saved));
            if (saved != null && category.getSourceCategoryId() == 0) {
                category.setSourceCategoryId(saved.getSourceCategoryId());
            }
            if (typeName != null) {
                model.addAttribute("typeName", typeName);
            }
            Category parent = saved == null ? null : categoryService.parentOf(saved);
            if (parent != null) {
                model.addAttribute("parentName", parent.getName());
                model.addAttribute("parentCode", parent.getCode());
            }
        }
        return Boolean.TRUE.equals(model.getAttribute("fragment")) ? FORM_BODY_VIEW : FORM_VIEW;
    }

    /**
     * 选模板的下拉框里的东西：全部列表模板、单页模板、内容模板（页面上按栏目类型挑出能用的）。
     * 修改时下拉框选中栏目现在记的那个
     */
    private void addTemplateOptions(Category category, Model model) {
        String prefix = sharedTemplates.prefix(currentSite.getId());
        Category saved = category.getId() == null ? null : categoryService.find(currentSite.getId(), category.getId());
        if (saved != null) {
            category.setTypeCode(saved.getTypeCode());
            if (category.getListTemplate() == null) {
                category.setListTemplate(saved.getListTemplate());
            }
            if (category.getDetailTemplate() == null) {
                category.setDetailTemplate(saved.getDetailTemplate());
            }
        }
        model.addAttribute("listOptions", templates.options(prefix, SiteTemplateStore.LIST, null));
        model.addAttribute("pageOptions", templates.options(prefix, SiteTemplateStore.PAGE, null));
        model.addAttribute("detailOptions", templates.all(prefix).stream()
                .filter(template -> SiteTemplateStore.DETAIL.equals(template.kind())).toList());
        model.addAttribute("singleTypeCodes", typeService.types().stream().map(CategoryTypeDefinition::getCode)
                .filter(code -> categoryService.isSinglePageType(code)).toList());
    }

    /** 列表上的搜索：栏目名称或简介里有关键词就算，英文不分大小写 */
    private List<Category> filterByKeyword(List<Category> categories, String keyword) {
        String word = keyword == null ? "" : keyword.trim().toLowerCase();
        if (word.isEmpty()) {
            return categories;
        }
        return categories.stream()
                .filter(category -> containsIgnoreCase(category.getName(), word)
                        || containsIgnoreCase(category.getDescription(), word))
                .toList();
    }

    private boolean containsIgnoreCase(String text, String lowerWord) {
        return text != null && text.toLowerCase().contains(lowerWord);
    }

    /** 栏目列表上显示类型用：类型的代号 → 名字 */
    private Map<String, String> typeNames() {
        Map<String, String> names = new HashMap<>();
        for (CategoryTypeDefinition type : typeService.types()) {
            names.put(type.getCode(), type.getName());
        }
        return names;
    }
}
