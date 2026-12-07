package com.kaifa.cms.admin.auth;

import java.io.IOException;
import java.util.Locale;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.kaifa.cms.common.ForbiddenResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 没登录不许上传文件。带文件的提交在这里就挡回去，文件一个字节都不收：
 * 程序收文件是在登录检查之前（先把整个文件存到硬盘上，再看是谁传的），不在这里挡的话，
 * 没登录的人反复传大文件就能把硬盘和网络占满。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class UploadLoginFilter extends OncePerRequestFilter {

    private static final String MULTIPART = "multipart/";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String type = request.getContentType();
        return type == null || !type.toLowerCase(Locale.ROOT).startsWith(MULTIPART);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LoginUser.SESSION_KEY) != null) {
            chain.doFilter(request, response);
            return;
        }
        // 告诉浏览器这次连接用完就断，没收的文件不再往这边传
        response.setHeader("Connection", "close");
        ForbiddenResponse.send(response, "请先登录");
    }
}
