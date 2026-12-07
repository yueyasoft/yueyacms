package com.kaifa.cms.template;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import com.kaifa.cms.common.BusinessException;

/**
 * 在线改模板、改样式的页面。栏目模板、站点的公用模板、站点的样式都用这一个页面，
 * 各自的入口（栏目管理、模板管理）算好要改哪个文件、回到哪里，交给这里显示和保存。
 * 一个模板有几个栏目共用时，入口在 model 里放一句 fileNote（哪些栏目在用），页面上显示出来。
 */
@Component
public class TemplateEditPage {

    private static final String FORM_VIEW = "admin/template/form";
    private static final String TEMPLATE_HINT = "这里只能改文件的内容。要换一个模板用，到栏目的「编辑」里选；"
            + "文件在程序目录的 template 文件夹里这个站点域名的文件夹下，也可以直接用编辑软件改";
    private static final String STYLE_HINT = "文件由程序建好，不能换成别的文件。"
            + "它在静态文件夹（默认叫 jingtai）里这个站点自己的文件夹下，也可以直接用编辑软件改";

    private final TemplateService templateService;

    public TemplateEditPage(TemplateService templateService) {
        this.templateService = templateService;
    }

    /** 修改页上除了文件内容以外的东西：页面标题、左侧要高亮的菜单、保存时提交的地址、点"返回"去的地址 */
    public record Place(String title, String active, String saveUrl, String backUrl) {
    }

    /** 显示模板的修改页。file 是要改的模板文件 */
    public String show(Model model, Place place, String file) {
        return show(model, place, file, TEMPLATE_HINT, templateService.read(file));
    }

    /**
     * 保存模板。成功返回 null，调用的地方自己决定接下来去哪；
     * 写法有错时返回修改页（上面带着错误提示和用户刚才改的内容），调用的地方直接把它返回出去。
     */
    public String save(Model model, Place place, String file, String content) {
        try {
            templateService.save(file, content);
            return null;
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return show(model, place, file, TEMPLATE_HINT, content);
        }
    }

    /** 显示站点样式的修改页。prefix 是站点的前缀（域名） */
    public String showStyle(Model model, Place place, String prefix) {
        return show(model, place, templateService.styleFile(prefix), STYLE_HINT, templateService.readStyle(prefix));
    }

    /** 保存站点的样式，返回值的意思和 save 一样 */
    public String saveStyle(Model model, Place place, String prefix, String content) {
        try {
            templateService.saveStyle(prefix, content);
            return null;
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return show(model, place, templateService.styleFile(prefix), STYLE_HINT, content);
        }
    }

    private String show(Model model, Place place, String file, String fileHint, String content) {
        model.addAttribute("pageTitle", place.title());
        model.addAttribute("activeMenu", place.active());
        model.addAttribute("fileName", file);
        model.addAttribute("fileHint", fileHint);
        model.addAttribute("fileContent", content);
        model.addAttribute("saveUrl", place.saveUrl());
        model.addAttribute("backUrl", place.backUrl());
        return FORM_VIEW;
    }
}
