package com.kaifa.cms.system.user;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.LoginGuard;
import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 登录人修改自己密码的页面。只要登录了就能用，不需要菜单权限。
 * 原密码输错和登录输错算在一起，同一个 IP 输错太多次就暂时不能再核对（见 LoginGuard），免得在这里绕过登录页去猜。
 */
@Controller
@RequestMapping("/admin/password")
public class MyPasswordController {

    private static final String FORM_VIEW = "admin/password";

    private final UserService userService;
    private final OperateLogService operateLog;
    private final LoginGuard loginGuard;

    public MyPasswordController(UserService userService, OperateLogService operateLog, LoginGuard loginGuard) {
        this.userService = userService;
        this.operateLog = operateLog;
        this.loginGuard = loginGuard;
    }

    @GetMapping
    public String form() {
        return FORM_VIEW;
    }

    @PostMapping
    public String save(@RequestParam(defaultValue = "") String oldPassword,
            @RequestParam(defaultValue = "") String newPassword,
            @RequestParam(defaultValue = "") String confirmPassword,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser,
            HttpServletRequest request, Model model, RedirectAttributes redirect) {
        String ip = request.getRemoteAddr();
        long lockedMinutes = loginGuard.lockedMinutes(ip);
        if (lockedMinutes > 0) {
            model.addAttribute("error", "原密码输错次数太多，请 " + lockedMinutes + " 分钟后再试");
            return FORM_VIEW;
        }
        try {
            userService.changeOwnPassword(loginUser.getId(), oldPassword, newPassword, confirmPassword);
        } catch (WrongPasswordException e) {
            loginGuard.failed(ip, loginUser.getUsername());
            model.addAttribute("error", e.getMessage());
            return FORM_VIEW;
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return FORM_VIEW;
        }
        operateLog.record(null, "修改自己的密码", null);
        redirect.addFlashAttribute("message", "密码已修改，下次登录请用新密码");
        return "redirect:/admin/password";
    }
}
