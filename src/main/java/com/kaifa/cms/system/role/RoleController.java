package com.kaifa.cms.system.role;

import java.util.List;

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

/**
 * 后台角色管理页面：列表、新增、修改（名称、说明、能用哪些菜单、发布的内容要不要审核）、删除。
 */
@Controller
@RequestMapping("/admin/role")
@RequireMenu(RoleController.MENU)
public class RoleController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "role";

    private static final String LIST_VIEW = "admin/role/list";
    private static final String FORM_VIEW = "admin/role/form";
    private static final String REDIRECT_LIST = "redirect:/admin/role";

    private final RoleService roleService;
    private final OperateLogService operateLog;

    public RoleController(RoleService roleService, OperateLogService operateLog) {
        this.roleService = roleService;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("roles", roleService.list());
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return form(new SysRole(), List.of(), model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable int id, Model model, RedirectAttributes redirect) {
        SysRole role = roleService.find(id);
        if (role == null) {
            redirect.addFlashAttribute("error", "角色不存在，可能已被删除");
            return REDIRECT_LIST;
        }
        if (role.isAllModules()) {
            redirect.addFlashAttribute("error", "超级管理员角色固定拥有全部菜单，不能修改");
            return REDIRECT_LIST;
        }
        return form(role, roleService.moduleCodes(id), model);
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(required = false) List<String> moduleCodes,
            @RequestParam(defaultValue = "false") boolean needReview,
            Model model, RedirectAttributes redirect) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setName(name);
        role.setDescription(description);
        role.setNeedReview(needReview);
        List<String> codes = moduleCodes == null ? List.of() : moduleCodes;
        try {
            roleService.save(role, codes);
        } catch (BusinessException e) {
            // 新增到一半失败时编号可能已经填上，恢复成提交时的样子，表单才会仍然按"新增"显示
            role.setId(id);
            model.addAttribute("error", e.getMessage());
            return form(role, codes, model);
        }
        operateLog.record(MENU, id == null ? "新增角色" : "修改角色",
                role.getName() + "，能使用的菜单：" + roleService.menuNames(codes)
                        + (needReview ? "，发布的内容要审核" : "，发布的内容不用审核"));
        redirect.addFlashAttribute("message", "角色已保存");
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes redirect) {
        // 先把角色取出来，删除以后就取不到名称了
        SysRole role = roleService.find(id);
        try {
            roleService.delete(id);
            operateLog.record(MENU, "删除角色", role.getName());
            redirect.addFlashAttribute("message", "角色已删除");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    private String form(SysRole role, List<String> checkedCodes, Model model) {
        model.addAttribute("role", role);
        model.addAttribute("checkedCodes", checkedCodes);
        model.addAttribute("groups", roleService.menuGroups());
        return FORM_VIEW;
    }
}
