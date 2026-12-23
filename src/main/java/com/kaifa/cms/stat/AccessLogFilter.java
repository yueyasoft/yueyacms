package com.kaifa.cms.stat;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.kaifa.cms.system.site.CurrentSite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 访问日志：前台的每次页面请求（页面、搜索、网站地图、robots.txt，连找不到的网址也算），
 * 不管是人、蜘蛛还是采集程序，发完以后记一笔，交给 StatRecorder 攒着成批写库，不耽误页面发出去。
 * 后台、图片附件、样式脚本、浏览量计数、统计脚本报回来的、申请证书时对方来确认域名的这些不记：它们不是"看了一页"。
 * IP 用的是直接连过来的那个地址：程序不放在别的服务器后面，不看请求头里自称的 IP（那个能乱填）。
 */
@Component
public class AccessLogFilter extends OncePerRequestFilter {

    /** 这些开头的网址不记 */
    private static final List<String> SKIPPED = List.of("/admin", "/upload/", "/assets/", "/theme/", "/hit/",
            "/stat/", "/api/", "/favicon.ico", "/error", "/.well-known/acme-challenge/");

    private final CurrentSite currentSite;
    private final StatRecorder recorder;

    public AccessLogFilter(CurrentSite currentSite, StatRecorder recorder) {
        this.currentSite = currentSite;
        this.recorder = recorder;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return SKIPPED.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } finally {
            record(request, response);
        }
    }

    private void record(HttpServletRequest request, HttpServletResponse response) {
        int siteId = currentSite.getId();
        if (siteId <= 0) {
            return;
        }
        String userAgent = request.getHeader("User-Agent");
        String query = request.getQueryString();
        String path = request.getRequestURI().substring(request.getContextPath().length());
        StatRecords.Access row = new StatRecords.Access();
        row.createdAt = LocalDateTime.now();
        row.ip = request.getRemoteAddr();
        row.method = StatRecords.cut(request.getMethod(), 10);
        row.url = StatRecords.cut(query == null ? path : path + "?" + query, 500);
        row.status = response.getStatus();
        row.kind = UserAgents.kind(userAgent);
        row.spider = UserAgents.spider(userAgent);
        row.userAgent = StatRecords.cut(userAgent, 500);
        row.referer = StatRecords.cut(request.getHeader("Referer"), 500);
        recorder.addAccess(siteId, row);
    }
}
