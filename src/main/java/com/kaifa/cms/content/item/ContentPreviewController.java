package com.kaifa.cms.content.item;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.front.FrontPages;
import com.kaifa.cms.front.PageRenderException;
import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 后台预览一条内容：按这个栏目的内容模板现拼一页出来看，草稿、已下线的也能看。
 * 只有登录后台的人能打开；这一页不写成文件，访客看不到。
 * 后台的域名就是这个站点的域名，所以页面里的样式、图片和访客看到的是同一份。
 */
@Controller
@RequireMenu(ContentController.MENU)
public class ContentPreviewController {

    private static final MediaType HTML = new MediaType("text", "html", StandardCharsets.UTF_8);
    private static final MediaType TEXT = new MediaType("text", "plain", StandardCharsets.UTF_8);

    private final FrontPages pages;
    private final SiteService siteService;
    private final CategoryService categoryService;
    private final CurrentSite currentSite;

    public ContentPreviewController(FrontPages pages, SiteService siteService, CategoryService categoryService,
            CurrentSite currentSite) {
        this.pages = pages;
        this.siteService = siteService;
        this.categoryService = categoryService;
        this.currentSite = currentSite;
    }

    @GetMapping("/admin/content/{categoryId}/{id}/preview")
    public ResponseEntity<String> preview(@PathVariable int categoryId, @PathVariable long id) {
        Site site = siteService.find(currentSite.getId());
        Category category = site == null ? null : categoryService.find(site.getId(), categoryId);
        if (category == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        try {
            String html = pages.content(pages.open(site), category, id, false);
            if (html == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return ResponseEntity.ok().contentType(HTML).body(html);
        } catch (PageRenderException e) {
            // 模板有错时把原因直接显示出来，方便改模板的人对照
            return ResponseEntity.ok().contentType(TEXT).body("预览不出来。" + e.getMessage());
        }
    }
}
