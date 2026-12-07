package com.kaifa.cms.admin.auth;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.kaifa.cms.system.log.OperateLogService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 后台登录和退出。输错过密码要填验证码，同一个 IP 输错太多次暂时不让登录（见 LoginGuard）。
 */
@Controller
public class LoginController {

    private static final String LOGIN_VIEW = "admin/login";

    private final AuthService authService;
    private final OperateLogService operateLog;
    private final LoginGuard loginGuard;
    private final LoginCaptcha loginCaptcha;

    public LoginController(AuthService authService, OperateLogService operateLog, LoginGuard loginGuard,
            LoginCaptcha loginCaptcha) {
        this.authService = authService;
        this.operateLog = operateLog;
        this.loginGuard = loginGuard;
        this.loginCaptcha = loginCaptcha;
    }

    @GetMapping("/admin/login")
    public String loginPage(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LoginUser.SESSION_KEY) != null) {
            return "redirect:/admin";
        }
        model.addAttribute("captcha", loginGuard.needCaptcha(request.getRemoteAddr(), ""));
        return LOGIN_VIEW;
    }

    @GetMapping("/admin/login/captcha")
    public void captcha(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType(MediaType.IMAGE_PNG_VALUE);
        response.setHeader("Cache-Control", "no-store");
        loginCaptcha.write(request.getSession(true), response.getOutputStream());
    }

    @PostMapping("/admin/login")
    public String login(@RequestParam(defaultValue = "") String username,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "") String captcha,
            HttpServletRequest request, Model model) {
        String ip = request.getRemoteAddr();
        String name = username.trim();
        model.addAttribute("username", username);
        // 锁住期间、验证码不对时都不核对密码，也不记日志：被人狂刷时日志不会被刷满
        long lockedMinutes = loginGuard.lockedMinutes(ip);
        if (lockedMinutes > 0) {
            return fail(model, ip, name, lockedMessage(lockedMinutes));
        }
        if (loginGuard.needCaptcha(ip, name) && !loginCaptcha.verify(request.getSession(false), captcha)) {
            return fail(model, ip, name, captcha.isBlank() ? "请填写验证码" : "验证码不正确");
        }
        LoginUser loginUser = authService.login(name, password);
        if (loginUser == null) {
            loginGuard.failed(ip, name);
            lockedMinutes = loginGuard.lockedMinutes(ip);
            operateLog.recordLogin(null, name, lockedMinutes > 0 ? "登录失败，这个 IP 已暂停登录" : "登录失败");
            return fail(model, ip, name, lockedMinutes > 0 ? lockedMessage(lockedMinutes) : "账号或密码不正确");
        }
        loginGuard.succeeded(ip, name);
        HttpSession session = request.getSession(true);
        // 登录成功后换一个新的会话编号，防止别人用登录前的旧编号冒用身份
        request.changeSessionId();
        session.setAttribute(LoginUser.SESSION_KEY, loginUser);
        operateLog.recordLogin(loginUser.getId(), loginUser.getUsername(), "登录");
        return "redirect:/admin";
    }

    @PostMapping("/admin/logout")
    public String logout(HttpSession session) {
        operateLog.record(null, "退出", null);
        session.invalidate();
        return "redirect:/admin/login";
    }

    private String fail(Model model, String ip, String username, String error) {
        model.addAttribute("error", error);
        model.addAttribute("captcha", loginGuard.needCaptcha(ip, username));
        return LOGIN_VIEW;
    }

    private static String lockedMessage(long minutes) {
        return "密码输错次数太多，请 " + minutes + " 分钟后再试";
    }
}
