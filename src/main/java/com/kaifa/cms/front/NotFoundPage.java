package com.kaifa.cms.front;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.View;

import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 访客打开不存在的网址时，把这个站点自己的"找不到页面"发给他（状态仍然是 404）。
 * 这一页是后台点「生成404页面」时用站点的 404 模板生成好的文件（站点静态文件夹里的 404.html），这里只是把它发出去。
 * 后台和发布接口的地址不归这里管；站点还没生成过这个文件、或者站点停用了，就用程序统一的出错页。
 */
@Component
public class NotFoundPage implements ErrorViewResolver {

    /** 站点的"找不到页面"在它的静态文件夹里叫什么 */
    public static final String FILE = "404.html";
    private static final String HTML_TYPE = "text/html;charset=UTF-8";
    /** 这些地址开头的不是前台页面，出错时不显示站点的页面 */
    private static final String[] OTHER_PATHS = { "/admin", "/api/", "/hit/" };

    private final CurrentSite currentSite;
    private final SiteService siteService;
    private final StaticStore store;

    public NotFoundPage(CurrentSite currentSite, SiteService siteService, StaticStore store) {
        this.currentSite = currentSite;
        this.siteService = siteService;
        this.store = store;
    }

    /** 返回 null 表示这里不管，交给程序统一的出错页 */
    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status,
            Map<String, Object> model) {
        if (status != HttpStatus.NOT_FOUND
                || !isFrontPath(request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI))) {
            return null;
        }
        Site site = siteService.findEnabled(currentSite.getId());
        Path file = site == null ? null : store.find(site.getPrefix(), FILE);
        if (file == null) {
            return null;
        }
        byte[] html;
        try {
            html = Files.readAllBytes(file);
        } catch (IOException e) {
            return null;
        }
        View view = (viewModel, viewRequest, response) -> {
            response.setContentType(HTML_TYPE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getOutputStream().write(html);
        };
        return new ModelAndView(view);
    }

    /** path 是访客本来要打开的地址 */
    private boolean isFrontPath(Object path) {
        String text = path == null ? "" : path.toString();
        for (String other : OTHER_PATHS) {
            if (text.startsWith(other)) {
                return false;
            }
        }
        return true;
    }
}
