package com.kaifa.cms.admin.auth;

import java.io.OutputStream;

import org.springframework.stereotype.Component;

import cn.hutool.captcha.LineCaptcha;
import cn.hutool.captcha.generator.RandomGenerator;
import jakarta.servlet.http.HttpSession;

/**
 * 后台登录的图形验证码：画一张图，图上的字记在这个浏览器的会话里，登录时比对。
 */
@Component
public class LoginCaptcha {

    private static final String SESSION_KEY = "loginCaptcha";
    /** 去掉了容易看错的 0 o 1 l i */
    private static final String CHARS = "23456789abcdefghjkmnpqrstuvwxyz";
    private static final int LENGTH = 4;
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int LINES = 20;

    /** 画一张新的验证码图写给浏览器，原来那张作废 */
    public void write(HttpSession session, OutputStream out) {
        LineCaptcha captcha = new LineCaptcha(WIDTH, HEIGHT, new RandomGenerator(CHARS, LENGTH), LINES);
        session.setAttribute(SESSION_KEY, captcha.getCode());
        captcha.write(out);
    }

    /** 比对填的验证码，不分大小写。比对一次就作废，不能拿一张图反复试 */
    public boolean verify(HttpSession session, String input) {
        if (session == null) {
            return false;
        }
        Object code = session.getAttribute(SESSION_KEY);
        session.removeAttribute(SESSION_KEY);
        return code != null && !input.isBlank() && code.toString().equalsIgnoreCase(input.trim());
    }
}
