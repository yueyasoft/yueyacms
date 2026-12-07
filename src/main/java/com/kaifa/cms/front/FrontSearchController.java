package com.kaifa.cms.front;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 站内搜索的地址：/search?q=搜索词&page=页码，还可以加 category=栏目英文代号 只搜一个栏目。
 * 搜索词是访客临时填的，没法提前生成成文件，所以这一页是访客来的时候当场拼出来的，
 * 用的是站点的搜索结果页模板。只搜标题，只搜访问的域名对应的那个站点。
 */
@RestController
public class FrontSearchController {

    private final CurrentSite currentSite;
    private final SiteService siteService;
    private final FrontPages pages;

    public FrontSearchController(CurrentSite currentSite, SiteService siteService, FrontPages pages) {
        this.currentSite = currentSite;
        this.siteService = siteService;
        this.pages = pages;
    }

    /** 站点不存在或已停用时当作不存在。搜索词没填时照样显示这一页，只是没有结果 */
    @GetMapping(value = FrontUrls.SEARCH_PATTERN, produces = "text/html;charset=UTF-8")
    public String search(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "1") String page) {
        Site site = siteService.findEnabled(currentSite.getId());
        if (site == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return pages.searchPage(pages.open(site), q, category, pageNumber(page));
    }

    /** 页码写得不对（不是数字、太大）就当第 1 页 */
    private int pageNumber(String text) {
        try {
            return Math.max(1, Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
