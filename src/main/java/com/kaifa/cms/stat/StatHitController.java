package com.kaifa.cms.stat;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 统计脚本报回来的地址：页面打开以后，页面上的统计脚本（assets/front/stat.js）来这里报一次，就是一次真实访问。
 * 能跑脚本的才是真人；谷歌这类蜘蛛也会跑脚本，所以身份标识是蜘蛛、是程序的不记。
 * 报回来的东西是访客交上来的，长度、写法都检查过才记。什么情况都只回一个空的"收到了"，不告诉对方记没记。
 */
@RestController
public class StatHitController {

    /** 访客编号：浏览器里存的 32 位随机号 */
    private static final Pattern VISITOR_ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern SCREEN = Pattern.compile("[0-9]{1,5}x[0-9]{1,5}");

    private final CurrentSite currentSite;
    private final SiteService siteService;
    private final StatRecorder recorder;

    public StatHitController(CurrentSite currentSite, SiteService siteService, StatRecorder recorder) {
        this.currentSite = currentSite;
        this.siteService = siteService;
        this.recorder = recorder;
    }

    /** u 看的页面（不带域名），r 来路，t 页面标题，s 屏幕大小，v 访客编号，n 是不是第一次来（1 是） */
    @PostMapping(FrontUrls.STAT_HIT)
    public ResponseEntity<Void> hit(@RequestParam(defaultValue = "") String u,
            @RequestParam(defaultValue = "") String r, @RequestParam(defaultValue = "") String t,
            @RequestParam(defaultValue = "") String s, @RequestParam(defaultValue = "") String v,
            @RequestParam(defaultValue = "") String n, HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        Site site = siteService.findEnabled(currentSite.getId());
        boolean valid = site != null && site.getDomain() != null && VISITOR_ID.matcher(v).matches()
                && u.startsWith("/") && !u.startsWith("/admin")
                && UserAgents.OTHER.equals(UserAgents.kind(userAgent));
        if (valid) {
            recorder.addVisit(site.getId(), visit(site, u, r, t, s, v, n, request, userAgent));
        }
        return ResponseEntity.noContent().build();
    }

    private StatRecords.Visit visit(Site site, String url, String referer, String title, String screen,
            String visitorId, String isNew, HttpServletRequest request, String userAgent) {
        VisitSources.Source source = VisitSources.of(referer, site.getDomain());
        StatRecords.Visit row = new StatRecords.Visit();
        row.createdAt = LocalDateTime.now();
        row.visitorId = visitorId;
        row.newVisitor = "1".equals(isNew);
        row.ip = request.getRemoteAddr();
        row.url = StatRecords.cut(url, 500);
        row.title = StatRecords.cut(title, 200);
        row.referer = StatRecords.cut(referer, 500);
        row.source = source.source();
        row.sourceName = StatRecords.cut(source.name(), 100);
        row.device = UserAgents.device(userAgent);
        row.browser = UserAgents.browser(userAgent);
        row.os = UserAgents.os(userAgent);
        row.screen = SCREEN.matcher(screen).matches() ? screen : null;
        row.userAgent = StatRecords.cut(userAgent, 500);
        return row;
    }
}
