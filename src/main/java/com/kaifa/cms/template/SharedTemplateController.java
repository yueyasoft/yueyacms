package com.kaifa.cms.template;

import java.util.LinkedHashMap;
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

/**
 * 改当前站点的公用模板和样式，入口在「模板管理」页面下面的"公用模板"那一块。
 * 固定的有：页头导航、底部、公共外框、首页模板、标签页模板、搜索结果页模板、找不到页面模板、站点样式；另外可以自己起名新建、删除。
 * 模板在模板文件夹里这个站点的子文件夹下；样式是访客直接读的文件，在静态目录里这个站点的文件夹下。
 */
@Controller
@RequestMapping("/admin/shared-template")
@RequireMenu(TemplateService.REQUIRED_MENU)
public class SharedTemplateController {

    /** 网址里表示"样式"的那一段 */
    public static final String STYLE = "style";
    /** 固定的公用模板和样式：网址里的名字 → 显示的名称，按页面上排的顺序 */
    public static final Map<String, String> FIXED_LABELS = fixedLabels();

    /** 页面归在模板管理下面：左侧高亮它，操作记录也记在它名下 */
    private static final String MENU = TemplateService.REQUIRED_MENU;
    private static final String BASE_URL = "/admin/shared-template";
    private static final String BACK_URL = "/admin/template";
    private static final String REDIRECT_BACK = "redirect:" + BACK_URL;

    private final SharedTemplateService sharedTemplates;
    private final TemplateEditPage editPage;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public SharedTemplateController(SharedTemplateService sharedTemplates, TemplateEditPage editPage,
            CurrentSite currentSite, OperateLogService operateLog) {
        this.sharedTemplates = sharedTemplates;
        this.editPage = editPage;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    private static Map<String, String> fixedLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put(SiteTemplateStore.HEADER, "页头导航");
        labels.put(SiteTemplateStore.FOOTER, "底部");
        labels.put(SiteTemplateStore.LAYOUT, "公共外框");
        labels.put(SiteTemplateStore.HOME, "首页模板");
        labels.put(SiteTemplateStore.LINKS, "友情链接模板");
        labels.put(SiteTemplateStore.TAG, "标签页模板");
        labels.put(SiteTemplateStore.SEARCH, "搜索结果页模板");
        labels.put(SiteTemplateStore.NOT_FOUND, "找不到页面模板");
        labels.put(STYLE, "站点样式");
        return labels;
    }

    @GetMapping("/{name}")
    public String form(@PathVariable String name, Model model, RedirectAttributes redirect) {
        int siteId = currentSite.getId();
        if (STYLE.equals(name)) {
            try {
                return editPage.showStyle(model, place(name), sharedTemplates.prefix(siteId));
            } catch (BusinessException e) {
                redirect.addFlashAttribute("error", e.getMessage());
                return REDIRECT_BACK;
            }
        }
        String file = sharedTemplates.file(siteId, name);
        if (file == null) {
            return missing(redirect);
        }
        return editPage.show(model, place(name), file);
    }

    /** 保存后留在修改页，方便接着改 */
    @PostMapping("/{name}")
    public String save(@PathVariable String name, @RequestParam(defaultValue = "") String content, Model model,
            RedirectAttributes redirect) {
        int siteId = currentSite.getId();
        boolean style = STYLE.equals(name);
        String file = style ? null : sharedTemplates.file(siteId, name);
        if (!style && file == null) {
            return missing(redirect);
        }
        String errorView = style ? editPage.saveStyle(model, place(name), sharedTemplates.prefix(siteId), content)
                : editPage.save(model, place(name), file, content);
        if (errorView != null) {
            return errorView;
        }
        operateLog.record(MENU, "修改" + FIXED_LABELS.getOrDefault(name, "公用模板"), style ? null : file);
        redirect.addFlashAttribute("message", style ? "样式已保存，网站上马上生效" : "模板已保存。" + generateHint(name));
        return "redirect:" + BASE_URL + "/" + name;
    }

    /**
     * 改了哪个模板以后要到「生成静态」点哪个按钮。样式文件是访客直接读的、搜索结果页是访客来时当场拼的，都不用生成；
     * 页头、底部、公共外框和自己起名的公用模板是各种页面都带着的，每一类都要重新生成。
     */
    private String generateHint(String name) {
        return switch (name) {
            case SiteTemplateStore.SEARCH -> "搜索结果页不用生成，网站上马上生效";
            case SiteTemplateStore.HOME, SiteTemplateStore.LINKS -> "要让网站上跟着变，请到「生成静态」点「生成首页」";
            case SiteTemplateStore.TAG -> "要让网站上跟着变，请到「生成静态」点「生成标签」";
            case SiteTemplateStore.NOT_FOUND -> "要让网站上跟着变，请到「生成静态」点「生成404页面」";
            default -> "要让网站上跟着变，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次";
        };
    }

    /** 新建一个自己起名的公用模板，建好直接进它的修改页 */
    @PostMapping
    public String create(@RequestParam(defaultValue = "") String name, RedirectAttributes redirect) {
        try {
            String created = sharedTemplates.create(currentSite.getId(), name);
            operateLog.record(MENU, "新建公用模板", created);
            redirect.addFlashAttribute("message", "公用模板已建好。别的模板里写 <#include \"" + created
                    + ".ftlh\"> 就能把它的内容放进去");
            return "redirect:" + BASE_URL + "/" + created;
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_BACK;
        }
    }

    @PostMapping("/{name}/delete")
    public String delete(@PathVariable String name, RedirectAttributes redirect) {
        try {
            String file = sharedTemplates.delete(currentSite.getId(), name);
            operateLog.record(MENU, "删除公用模板", file);
            redirect.addFlashAttribute("message", "公用模板已删除。别的模板里要是还引用着它，请把那一句去掉，不然生成页面会报错");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_BACK;
    }

    private TemplateEditPage.Place place(String name) {
        String title = FIXED_LABELS.containsKey(name) ? FIXED_LABELS.get(name) : "公用模板：" + name;
        return new TemplateEditPage.Place(title, MENU, BASE_URL + "/" + name, BACK_URL);
    }

    private String missing(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "这个公用模板的文件不存在");
        return REDIRECT_BACK;
    }
}
