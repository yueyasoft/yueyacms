package com.kaifa.cms.generate;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentService;
import com.kaifa.cms.content.tag.Tag;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.front.FrontPages;
import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.front.NotFoundPage;
import com.kaifa.cms.front.PageRenderException;
import com.kaifa.cms.front.PagedHtml;
import com.kaifa.cms.front.SiteView;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 生成静态页面：把前台的首页、栏目页、内容页、标签页拼好，写成站点静态文件夹里的文件。
 * （站点静态文件夹里还有上传的文件、样式、脚本，那些不归这里管，这里只动页面文件。）
 * 两种用法：
 * 一是后台改了内容以后，马上把受影响的那几个页面重新生成：这条内容、它的上一篇下一篇、首页，
 * 还有所在栏目和相关标签的列表页——列表页只生成前几页（cms.quick-list-pages），后面的页留给整批生成，
 * 不然栏目里内容一多，发一篇就要重写成千上万个列表页；
 * 二是整批生成，一次只生成一类页面：首页、栏目页、内容页、标签页、404 页面，
 * 由后台的"生成静态"页面在后台任务里调用，列表页全部生成。（网站地图是另一类，见 SitemapGenerator。）
 * 某个页面的模板出错时，这个页面跳过并记进 GenerateReport，别的页面照常生成，原来的文件不动。
 * 现在一页一页挨着生成，没有做任何提速。
 */
@Service
public class StaticGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(StaticGenerator.class);
    /** 整批生成内容页时，一次从数据库里取多少个内容编号 */
    private static final int ID_BATCH_SIZE = 500;
    /** 整批生成时列表页不限页数 */
    private static final int ALL_PAGES = Integer.MAX_VALUE;

    private final FrontPages pages;
    private final FrontUrls urls;
    private final StaticStore store;
    private final SiteService siteService;
    private final ContentService contentService;
    private final TagService tagService;
    private final CategoryService categoryService;
    /** 后台改了内容以后，栏目和标签的列表页马上重新生成前几页 */
    private final int quickListPages;

    public StaticGenerator(FrontPages pages, FrontUrls urls, StaticStore store, SiteService siteService,
            ContentService contentService, TagService tagService, CategoryService categoryService,
            @Value("${cms.quick-list-pages}") int quickListPages) {
        if (quickListPages < 1) {
            throw new IllegalArgumentException("配置文件里的 cms.quick-list-pages 要填 1 或者更大的数字，现在是 " + quickListPages);
        }
        this.quickListPages = quickListPages;
        this.pages = pages;
        this.urls = urls;
        this.store = store;
        this.siteService = siteService;
        this.contentService = contentService;
        this.tagService = tagService;
        this.categoryService = categoryService;
    }

    /** 准备改这个栏目里的内容。接着对要改的每条内容调用 track，改完以后调用 contentChanged */
    public ContentChange watch(Category category) {
        return new ContentChange(category);
    }

    /** 记下要改（或者刚新增）的一条内容，连同它现在打的标签。改之前、改之后各调用一次也没关系 */
    public void track(ContentChange change, long contentId) {
        change.getContentIds().add(contentId);
        tagService.tagsOf(change.getCategory(), contentId).forEach(tag -> change.getTagIds().add(tag.getId()));
    }

    /**
     * 内容改完了，把受影响的页面重新生成：这些内容自己的页面（不是已发布状态的就把文件删掉）、
     * 它们的上一篇和下一篇、所在栏目的各页、首页、改动前后打过的标签的标签页。
     * 这里出任何错都不往外抛，只记在返回的结果里：内容已经保存成功了，不能因为页面没生成出来就说保存失败。
     */
    public GenerateReport contentChanged(ContentChange change) {
        GenerateReport report = new GenerateReport();
        try {
            refreshAfterChange(change, report);
        } catch (RuntimeException e) {
            fail(report, "", e);
        }
        return report;
    }

    /** 只生成首页 */
    public void home(Site site, GenerateReport report) {
        report.setTotal(1);
        report.setStage("首页");
        writeHome(pages.open(site), report);
    }

    /** 生成全部栏目的栏目页（各分页都生成），不生成内容页 */
    public void categoryPages(Site site, GenerateReport report) {
        SiteView view = pages.open(site);
        long total = 0;
        for (Category category : view.getCategories()) {
            total += listPageCount(category);
        }
        report.setTotal(total);
        for (Category category : view.getCategories()) {
            report.setStage("栏目页：" + category.getName());
            writeCategoryPages(view, category, ALL_PAGES, report);
        }
    }

    /** 生成一个栏目的栏目页（各分页都生成）。栏目已经不在了就什么都不做 */
    public void categoryPages(Site site, Category asked, GenerateReport report) {
        SiteView view = pages.open(site);
        Category category = view.find(asked.getId());
        if (category == null) {
            return;
        }
        report.setTotal(listPageCount(category));
        report.setStage("栏目页：" + category.getName());
        writeCategoryPages(view, category, ALL_PAGES, report);
    }

    /** 生成全部栏目的全部内容页，不生成栏目页。单页栏目没有内容页 */
    public void contentPages(Site site, GenerateReport report) {
        SiteView view = pages.open(site);
        long total = 0;
        for (Category category : view.getCategories()) {
            total += contentPageCount(category);
        }
        report.setTotal(total);
        for (Category category : view.getCategories()) {
            report.setStage("内容页：" + category.getName());
            writeContents(view, category, report);
        }
    }

    /** 生成一个栏目的全部内容页。栏目已经不在了就什么都不做 */
    public void contentPages(Site site, Category asked, GenerateReport report) {
        SiteView view = pages.open(site);
        Category category = view.find(asked.getId());
        if (category == null) {
            return;
        }
        report.setTotal(contentPageCount(category));
        report.setStage("内容页：" + category.getName());
        writeContents(view, category, report);
    }

    /** 生成全部标签页（各分页都生成） */
    public void tagPages(Site site, GenerateReport report) {
        SiteView view = pages.open(site);
        List<Tag> tags = tagService.all(site.getId());
        report.setTotal(tags.size());
        report.setStage("标签页");
        for (Tag tag : tags) {
            writeTagPages(view, tag, ALL_PAGES, report);
        }
    }

    /** 只生成"找不到页面"那一页 */
    public void notFound(Site site, GenerateReport report) {
        report.setTotal(1);
        report.setStage("404 页面");
        writeNotFound(pages.open(site), report);
    }

    /**
     * 栏目改了英文代号以后，把它原来网址下的静态文件夹删掉。path 是原来的栏目路径（大栏目是英文代号，
     * 下级栏目是"大栏目代号/下级栏目代号"）。下级栏目的内容页在大栏目下面，网址没变，不用动
     */
    public void removeCategory(int siteId, String path) {
        removeFolder(siteId, folderOf(urls.category(path)));
    }

    /**
     * 栏目被删除以后，把它在网站上的页面都删掉：栏目页的文件夹；
     * 下级栏目的内容页放在大栏目的文件夹里，要一个一个删掉（大栏目的文件夹整个删了，里面的就都没了）
     */
    public void removeCategory(Category category) {
        removeFolder(category.getSiteId(), category.getPath());
        Site site = siteService.find(category.getSiteId());
        if (!category.isChild() || site == null) {
            return;
        }
        try {
            long afterId = 0;
            while (true) {
                List<Long> ids = contentService.publishedIdsAfter(category, afterId, ID_BATCH_SIZE);
                if (ids.isEmpty()) {
                    return;
                }
                for (long id : ids) {
                    store.delete(site.getPrefix(), FrontUrls.fileOf(urls.contentOf(category.getContentFolder(), id)));
                }
                afterId = ids.get(ids.size() - 1);
            }
        } catch (RuntimeException e) {
            LOGGER.error("删除下级栏目的内容页出错：{} {}", site.getPrefix(), category.getPath(), e);
        }
    }

    /** 标签被删除（或者并进了别的标签）以后，把它的标签页删掉 */
    public void removeTag(int siteId, long tagId) {
        removeFolder(siteId, folderOf(urls.tagOf(tagId)));
    }

    /** 站点被删除以后，把它的静态文件夹整个删掉：页面、上传的文件、样式都在里面。prefix 是站点的前缀 */
    public void removeSite(String prefix) {
        try {
            store.deleteSite(prefix);
        } catch (RuntimeException e) {
            LOGGER.error("删除站点的静态文件夹出错：{}", prefix, e);
        }
    }

    /** 删不掉也不往外抛：后台的操作本身已经做成了，只在程序的运行记录里留一行 */
    private void removeFolder(int siteId, String folder) {
        Site site = siteService.find(siteId);
        if (site == null) {
            return;
        }
        try {
            store.deleteFolder(site.getPrefix(), folder);
        } catch (RuntimeException e) {
            LOGGER.error("删除静态文件夹出错：{} {}", site.getPrefix(), folder, e);
        }
    }

    private void refreshAfterChange(ContentChange change, GenerateReport report) {
        Site site = siteService.find(change.getCategory().getSiteId());
        if (site == null) {
            return;
        }
        SiteView view = pages.open(site);
        Category category = view.find(change.getCategory().getId());
        if (category == null) {
            // 栏目已经不在了，不用生成什么
            return;
        }
        Set<Long> contentIds = new LinkedHashSet<>(change.getContentIds());
        Set<Long> tagIds = new LinkedHashSet<>(change.getTagIds());
        for (long id : change.getContentIds()) {
            addIfPresent(contentIds, contentService.previousPublished(category, id));
            addIfPresent(contentIds, contentService.nextPublished(category, id));
            tagService.tagsOf(category, id).forEach(tag -> tagIds.add(tag.getId()));
        }
        for (long id : contentIds) {
            writeContent(view, category, id, report);
        }
        writeCategoryPages(view, category, quickListPages, report);
        if (category.getParent() != null) {
            // 大栏目的栏目页上也列着下级栏目的内容
            writeCategoryPages(view, category.getParent(), quickListPages, report);
        }
        writeHome(view, report);
        for (long tagId : tagIds) {
            Tag tag = tagService.find(site.getId(), tagId);
            if (tag != null) {
                writeTagPages(view, tag, quickListPages, report);
            }
        }
    }

    private void addIfPresent(Set<Long> ids, Content content) {
        if (content != null) {
            ids.add(content.getId());
        }
    }

    /** 一个栏目的栏目页有多少页。单页栏目只有一页 */
    private long listPageCount(Category category) {
        if (categoryService.isSinglePage(category)) {
            return 1;
        }
        long contents = contentService.countListed(category);
        return Math.max(1, (contents + category.getPageSize() - 1) / category.getPageSize());
    }

    /** 一个栏目有多少个内容页。单页栏目不发内容 */
    private long contentPageCount(Category category) {
        return categoryService.isSinglePage(category) ? 0 : contentService.countPublished(category);
    }

    private void writeContents(SiteView view, Category category, GenerateReport report) {
        if (categoryService.isSinglePage(category)) {
            // 单页栏目没有内容页
            return;
        }
        long afterId = 0;
        while (true) {
            List<Long> ids = contentService.publishedIdsAfter(category, afterId, ID_BATCH_SIZE);
            if (ids.isEmpty()) {
                return;
            }
            for (long id : ids) {
                writeContent(view, category, id, report);
            }
            afterId = ids.get(ids.size() - 1);
        }
    }

    private void writeHome(SiteView view, GenerateReport report) {
        String url = urls.home();
        try {
            write(view, url, pages.home(view), report);
        } catch (RuntimeException e) {
            fail(report, url, e);
        }
    }

    /** "找不到页面"那一页，访客打开不存在的网址时发给他（见 NotFoundPage） */
    private void writeNotFound(SiteView view, GenerateReport report) {
        try {
            store.writeText(view.getSite().getPrefix(), NotFoundPage.FILE, pages.notFoundPage(view));
            report.wrote();
        } catch (RuntimeException e) {
            fail(report, "/" + NotFoundPage.FILE, e);
        }
    }

    /** 一条内容的页面。内容不存在或者不是已发布状态，就把它的文件删掉 */
    private void writeContent(SiteView view, Category category, long id, GenerateReport report) {
        String url = urls.contentOf(category.getContentFolder(), id);
        try {
            String html = pages.content(view, category, id, true);
            if (html == null) {
                store.delete(view.getSite().getPrefix(), FrontUrls.fileOf(url));
            } else {
                write(view, url, html, report);
            }
        } catch (RuntimeException e) {
            fail(report, url, e);
        }
    }

    private void writeCategoryPages(SiteView view, Category category, int maxPages, GenerateReport report) {
        writePaged(view, urls.category(category), page -> pages.categoryPage(view, category, page),
                maxPages, report);
    }

    private void writeTagPages(SiteView view, Tag tag, int maxPages, GenerateReport report) {
        writePaged(view, urls.tag(tag), page -> pages.tagPage(view, tag, page), maxPages, report);
    }

    /**
     * 分页的页面：从第 1 页往后生成，最多生成 maxPages 页。
     * 一共的页数没超过 maxPages 时全部生成，再把以前留下的、页码比最后一页还大的文件删掉；
     * 超过时只生成前 maxPages 页，后面的页和多余的文件都不动，等整批生成时再处理。
     * firstPageUrl 是第 1 页的网址，pageMaker 负责拼出第几页。中间某一页出错就停下，后面的页保持原样。
     */
    private void writePaged(SiteView view, String firstPageUrl, IntFunction<PagedHtml> pageMaker, int maxPages,
            GenerateReport report) {
        int page = 1;
        int totalPages = 1;
        while (page <= totalPages && page <= maxPages) {
            String url = urls.paged(firstPageUrl, page);
            try {
                PagedHtml made = pageMaker.apply(page);
                totalPages = made.totalPages();
                write(view, url, made.html(), report);
            } catch (RuntimeException e) {
                fail(report, url, e);
                return;
            }
            page++;
        }
        if (totalPages <= maxPages) {
            store.deletePagesAfter(view.getSite().getPrefix(), folderOf(firstPageUrl), totalPages);
        }
    }

    private void write(SiteView view, String url, String html, GenerateReport report) {
        store.writeText(view.getSite().getPrefix(), FrontUrls.fileOf(url), html);
        report.wrote();
    }

    /** 以斜杠结尾的网址对应的文件夹，例如 /xinwen/ 对应 xinwen */
    private String folderOf(String url) {
        return url.substring(1, url.length() - 1);
    }

    /** 模板的错把原因告诉后台的人；别的错（多半是程序或硬盘的问题）另外记进程序的运行记录 */
    private void fail(GenerateReport report, String url, RuntimeException e) {
        if (e instanceof PageRenderException || e instanceof BusinessException) {
            report.failed(url, e.getMessage());
            return;
        }
        LOGGER.error("生成静态页面出错：{}", url, e);
        report.failed(url, "程序出错，" + e.getMessage());
    }
}
