package com.kaifa.cms.system.https;

import java.io.IOException;
import java.util.Locale;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 开了 https 的站点，用 http 来的一律 301 跳到 https 的同一个网址（和 nginx 的 return 301 https://... 一样）。
 * 排在所有处理前面：跳走的请求不进后台、不进接口、不记访问日志。
 * 只有申请证书时对方来确认域名的那个地址不跳。没开 https 的站点、认不出的域名照常用 http。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class HttpsRedirectFilter extends OncePerRequestFilter {

    private static final String ACME_PATH = "/.well-known/acme-challenge/";
    private static final int HTTPS_DEFAULT_PORT = 443;

    private final HttpsServer httpsServer;

    public HttpsRedirectFilter(HttpsServer httpsServer) {
        this.httpsServer = httpsServer;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String domain = request.getServerName() == null ? "" : request.getServerName().toLowerCase(Locale.ROOT);
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (request.isSecure() || path.startsWith(ACME_PATH) || !httpsServer.serves(domain)) {
            chain.doFilter(request, response);
            return;
        }
        int port = httpsServer.getHttpsPort();
        String query = request.getQueryString();
        response.setStatus(HttpServletResponse.SC_MOVED_PERMANENTLY);
        response.setHeader(HttpHeaders.LOCATION, "https://" + domain + (port == HTTPS_DEFAULT_PORT ? "" : ":" + port)
                + request.getRequestURI() + (query == null ? "" : "?" + query));
    }
}
