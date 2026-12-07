package com.kaifa.cms.system.user;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;

/**
 * 后台用户管理页面：列表、新增、修改（显示名称、角色、启用停用、重设密码）、删除。
 */
@Controller
@RequestMapping("/admin/user")
@RequireMenu(UserController.MENU)
public class UserController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "user";

    private static final String LIST_VIEW = "admin/user/list";
    private static final String FORM_VIEW = "admin/user/form";
    private static final String REDIRECT_LIST = "redirect:/admin/user";

    private final UserService userService;
    private final OperateLogService operateLog;

    public UserController(UserService userService, OperateLogService operateLog) {
        this.userService = userService;
        this.operateLog = operateLog;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.list());
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        SysUser user = new SysUser();
        user.setEnabled(true);
        return form(user, model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable long id, Model model, RedirectAttributes redirect) {
        SysUser user = userService.find(id);
        if (user == null) {
            redirect.addFlashAttribute("error", "账号不存在，可能已被删除");
            return REDIRECT_LIST;
        }
        return form(user, model);
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "") String username,
            @RequestParam(defaultValue = "") String nickname,
            @RequestParam(required = false) Integer roleId,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "false") boolean enabled,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser,
            Model model, RedirectAttributes redirect) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setNickname(nickname);
        user.setRoleId(roleId);
        user.setEnabled(enabled);
        try {
            userService.save(user, password, loginUser.getId());
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return form(user, model);
        }
        String detail = user.getUsername()
                + (user.isEnabled() ? "" : "，设为停用")
                + (id == null || password.isEmpty() ? "" : "，并重设了密码");
        operateLog.record(MENU, id == null ? "新增账号" : "修改账号", detail);
        redirect.addFlashAttribute("message", "账号已保存");
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        // 先把账号取出来，删除以后就取不到登录账号了
        SysUser user = userService.find(id);
        try {
            userService.delete(id, loginUser.getId());
            operateLog.record(MENU, "删除账号", user.getUsername());
            redirect.addFlashAttribute("message", "账号已删除");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LIST;
    }

    private String form(SysUser user, Model model) {
        model.addAttribute("user", user);
        model.addAttribute("roles", userService.roles());
        return FORM_VIEW;
    }
}
