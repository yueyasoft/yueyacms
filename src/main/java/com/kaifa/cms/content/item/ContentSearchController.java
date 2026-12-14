package com.kaifa.cms.content.item;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.query.ContentQueryService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台「全站内容」：当前站点所有能发内容的栏目的内容放在一页里搜、筛（和 WordPress 的"所有文章"一样），
 * 每条写着是哪个栏目的，点"修改"进它自己栏目的修改页。各栏目内容列表上的搜索框都提交到这里。
 * 条件：搜索词（标题或副标题里的字）、状态，都可以不填；没选状态时不含回收站里的。
 */
@Controller
@RequestMapping("/admin/content/search")
@RequireMenu(ContentController.MENU)
public class ContentSearchController {

    private static final String VIEW = "admin/content/search";
    private static final int PAGE_SIZE = 20;

    private final ContentQueryService queryService;
    private final ContentService contentService;
    private final CategoryService categoryService;
    private final CurrentSite currentSite;

    public ContentSearchController(ContentQueryService queryService, ContentService contentService,
            CategoryService categoryService, CurrentSite currentSite) {
        this.queryService = queryService;
        this.contentService = contentService;
        this.categoryService = categoryService;
        this.currentSite = currentSite;
    }

    @GetMapping
    public String search(ContentFilter filter, @RequestParam(defaultValue = "1") int page, Model model) {
        List<Category> all = categoryService.writableList(currentSite.getId());
        model.addAttribute("page", queryService.searchAll(all, filter, page, PAGE_SIZE));
        model.addAttribute("filter", filter);
        model.addAttribute("statusTabs", ContentStatusTab.of(contentService.statusCounts(all), filter.getStatus()));
        model.addAttribute("contentSearch", true);
        return VIEW;
    }
}
