package com.kaifa.cms.front;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentRef;
import com.kaifa.cms.content.item.ContentService;
import com.kaifa.cms.content.link.LinkService;
import com.kaifa.cms.content.query.ContentQuery;
import com.kaifa.cms.content.query.ContentQueryService;
import com.kaifa.cms.content.tag.Tag;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;
import com.kaifa.cms.template.SiteTemplateStore;

/**
 * 前台（访客看到的网站）的几种页面：首页、栏目页、内容页、标签页、搜索结果页、找不到页面，在这里取数据、套模板，拼成网页文字。
 * 首页、标签页用站点的首页模板、标签页模板；栏目页、内容页用这个栏目自己固定的列表模板、内容模板。
 * 只显示设为"显示"的栏目和"已发布"的内容。拼好的文字由生成静态页面的地方写成文件，这里不写文件。
 * <p>
 * 模板里能用的东西：site 站点、nav 导航里的栏目（只有大栏目，每个大栏目的 children 是它的下级栏目）、
 * categories 前台能看到的全部栏目（大栏目和下级栏目都在里面）、urls 拼网址的工具、
 * prefix 站点的前缀（域名，也是它的模板文件夹的名字）、styleUrl 站点样式文件的网址；
 * 首页另有 contents；栏目页另有 category（下级栏目的 category.parent 是它的大栏目，大栏目的 category.children
 * 是它的下级栏目）、page（大栏目的栏目页连下级栏目的内容一起列）；
 * 内容页另有 category、content、fieldViews、tags，以及上一篇 previous、下一篇 next（没有时没有）；
 * 标签页另有 tag、page；搜索结果页另有 keyword、page、query。
 */
@Component
public class FrontPages {

    private static final int HOME_CONTENT_COUNT = 10;
    private static final int TAG_PAGE_SIZE = 10;
    private static final int SEARCH_PAGE_SIZE = 10;
    /** 搜索词最多留多少个字，多出来的截掉 */
    private static final int SEARCH_KEYWORD_MAX_LENGTH = 50;

    private final SiteService siteService;
    private final CategoryService categoryService;
    private final ContentService contentService;
    private final ContentQueryService queryService;
    private final TagService tagService;
    private final LinkService linkService;
    private final SiteAssets siteAssets;
    private final FrontUrls frontUrls;
    private final PageRenderer renderer;

    public FrontPages(SiteService siteService, CategoryService categoryService, ContentService contentService,
            ContentQueryService queryService, TagService tagService, LinkService linkService,
            SiteAssets siteAssets, FrontUrls frontUrls, PageRenderer renderer) {
        this.queryService = queryService;
        this.siteService = siteService;
        this.categoryService = categoryService;
        this.contentService = contentService;
        this.tagService = tagService;
        this.linkService = linkService;
        this.siteAssets = siteAssets;
        this.frontUrls = frontUrls;
        this.renderer = renderer;
    }

    /** 准备好一个站点每个页面都要用的东西 */
    public SiteView open(Site site) {
        // 公共外框、页头导航、底部别的模板都要引用，样式和脚本页面里要用，先保证它们在
        siteService.templateFile(site, SiteTemplateStore.LAYOUT);
        siteAssets.ensure(site.getPrefix());
        List<Category> nav = categoryService.visibleList(site.getId());
        List<Category> categories = new ArrayList<>();
        for (Category top : nav) {
            categories.add(top);
            categories.addAll(top.getChildren());
        }
        Map<String, Object> shared = new HashMap<>();
        shared.put("site", site);
        shared.put("nav", nav);
        shared.put("categories", categories);
        shared.put("urls", frontUrls);
        shared.put("prefix", site.getPrefix());
        shared.put("styleUrl", FrontUrls.STYLE);
        shared.put("rc", renderer.requestContext());
        // 本站的友情链接。由首页模板引入的友情链接模板显示，别的模板要用也拿得到
        shared.put("links", linkService.visible(site.getId()));
        // 告诉通用翻页条：这是生成成文件的页面，翻页的网址是 index_页码.html
        shared.put("staticPages", true);
        return new SiteView(site, categories, shared);
    }

    /** 首页：全站各栏目里最新发布的内容 */
    public String home(SiteView view) {
        Site site = view.getSite();
        Map<String, Object> model = view.model();
        ContentQuery latest = new ContentQuery();
        latest.setCategories(view.getCategories());
        latest.setCount(HOME_CONTENT_COUNT);
        model.put("contents", queryService.list(latest));
        return renderer.render(siteService.templateFile(site, SiteTemplateStore.HOME), model);
    }

    /**
     * 栏目页的第 page 页，用这个栏目自己的列表模板，每页几条看栏目的设置。
     * 单页栏目不发内容：它的栏目页就是它自己的单页模板，只有一页，不分页、不列内容。
     */
    public PagedHtml categoryPage(SiteView view, Category asked, int page) {
        Category category = shown(view, asked);
        Map<String, Object> model = view.model();
        model.put("category", category);
        if (categoryService.isSinglePage(category)) {
            String html = renderer.render(categoryService.templateFile(category, SiteTemplateStore.LIST), model);
            return new PagedHtml(html, 1);
        }
        PageResult<Content> contents = contentService.publishedPage(category, page, category.getPageSize());
        model.put("page", contents);
        String html = renderer.render(categoryService.templateFile(category, SiteTemplateStore.LIST), model);
        return new PagedHtml(html, contents.getTotalPages());
    }

    /**
     * 内容页，用这个栏目自己的内容模板。publishedOnly 为 true 时只认已发布的内容（生成静态页面用），
     * 为 false 时草稿、已下线的也照样拼出来（后台预览用）。内容不存在返回 null。
     */
    public String content(SiteView view, Category asked, long id, boolean publishedOnly) {
        Category category = shown(view, asked);
        Content content = publishedOnly ? contentService.findPublished(category, id)
                : contentService.findForDisplay(category, id);
        if (content == null) {
            return null;
        }
        Map<String, Object> model = view.model();
        model.put("category", category);
        model.put("content", content);
        model.put("fieldViews", contentService.fieldViews(category, content));
        model.put("tags", tagService.tagsOf(category, id));
        // 上一篇、下一篇没有的时候不放进去，模板里用 previous?? 判断
        Content previous = contentService.previousPublished(category, id);
        if (previous != null) {
            model.put("previous", previous);
        }
        Content next = contentService.nextPublished(category, id);
        if (next != null) {
            model.put("next", next);
        }
        String template = categoryService.templateFile(category, SiteTemplateStore.DETAIL);
        // 单页栏目没有内容模板，不会有内容页
        return template == null ? null : renderer.render(template, model);
    }

    /**
     * 搜索结果页，用站点的搜索结果页模板。这一页不生成成文件，访客搜索时当场拼。
     * keyword 是访客填的搜索词，只在标题里找；categoryCode 不是空的就只搜这一个栏目（代号不对就什么都搜不到）。
     */
    public String searchPage(SiteView view, String keyword, String categoryCode, int page) {
        String word = keyword == null ? "" : keyword.trim();
        if (word.length() > SEARCH_KEYWORD_MAX_LENGTH) {
            word = word.substring(0, SEARCH_KEYWORD_MAX_LENGTH);
        }
        String code = categoryCode == null ? "" : categoryCode.trim();
        List<Category> categories = view.getCategories().stream()
                .filter(category -> !categoryService.isSinglePage(category))
                .filter(category -> code.isEmpty() || category.getCode().equals(code))
                .toList();
        String query = "q=" + URLEncoder.encode(word, StandardCharsets.UTF_8);
        if (!code.isEmpty()) {
            query += "&category=" + URLEncoder.encode(code, StandardCharsets.UTF_8);
        }
        Map<String, Object> model = view.model();
        model.put("keyword", word);
        model.put("page", queryService.searchByTitle(categories, word, page, SEARCH_PAGE_SIZE));
        model.put("query", query);
        // 这一页不是生成好的文件，翻页的网址是 ?page=页码
        model.put("staticPages", false);
        return renderer.render(siteService.templateFile(view.getSite(), SiteTemplateStore.SEARCH), model);
    }

    /**
     * 页面上用的栏目要带着上下级（模板里要用 category.parent、category.children，大栏目的列表要连下级栏目的内容）：
     * 前台能看到的就换成 SiteView 里那个；看不到的（后台预览隐藏栏目的内容）照原样
     */
    private Category shown(SiteView view, Category category) {
        Category found = view.find(category.getId());
        return found == null ? category : found;
    }

    /** 找不到页面时显示的那一页，用站点的"找不到页面"模板 */
    public String notFoundPage(SiteView view) {
        return renderer.render(siteService.templateFile(view.getSite(), SiteTemplateStore.NOT_FOUND), view.model());
    }

    /** 标签页的第 page 页：这个站点各栏目里打了这个标签的已发布内容，用站点的标签页模板 */
    public PagedHtml tagPage(SiteView view, Tag tag, int page) {
        List<Category> categories = view.getCategories();
        PageResult<ContentRef> refs = tagService.publishedPage(tag.getId(), categories, page, TAG_PAGE_SIZE);
        Map<String, Object> model = view.model();
        model.put("tag", tag);
        model.put("page", new PageResult<>(contentService.byRefs(refs.getItems(), categories),
                refs.getPage(), refs.getPageSize(), refs.getTotal()));
        String html = renderer.render(siteService.templateFile(view.getSite(), SiteTemplateStore.TAG), model);
        return new PagedHtml(html, refs.getTotalPages());
    }
}
