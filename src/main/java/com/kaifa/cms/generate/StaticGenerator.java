package com.kaifa.cms.generate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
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
import com.kaifa.cms.content.item.SpecialFolder;
import com.kaifa.cms.content.tag.Tag;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.front.ContentPageBatch;
import com.kaifa.cms.front.FrontPages;
import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.front.NotFoundPage;
import com.kaifa.cms.front.PageRenderException;
import com.kaifa.cms.front.PagedHtml;
import com.kaifa.cms.front.SiteView;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.annotation.PreDestroy;

/**
 * 生成静态页面：把前台的首页、栏目页、内容页、标签页拼好，写成站点静态文件夹里的文件。
 * （站点静态文件夹里还有上传的文件、样式、脚本，那些不归这里管，这里只动页面文件。）
 * 两种用法：
 * 一是后台改了内容以后，马上把受影响的那几个页面重新生成：这条内容、它的上一篇下一篇、首页，
 * 调用这个栏目的专题栏目里关键词和它的标签或关键词对得上的专题页，
 * 还有所在栏目和相关标签的列表页——列表页只生成前几页（cms.quick-list-pages），后面的页留给整批生成，
 * 不然栏目里内容一多，发一篇就要重写成千上万个列表页；
 * 二是整批生成，一次只生成一类页面：首页、栏目页、内容页、标签页、404 页面，
 * 由后台的"生成静态"页面在后台任务里调用，列表页全部生成。（网站地图是另一类，见 SitemapGenerator。）
 * 某个页面的模板出错时，这个页面跳过并记进 GenerateReport，别的页面照常生成，原来的文件不动。
 * <p>
 * 整批生成的提速（对标站群程序的做法）：
 * 内容页分成一段一段（每段 CONTENT_TASK_SIZE 条）交给几个生成线程同时做（线程数是 cms.generate-threads）；
 * 每一段的内容、字段、上一篇下一篇、标签一次查出来，不一页一页查（见 FrontPages.prepareContents）；
 * 模板里条件一样的 contentList 整批只查一次，随机取的编号读进内存一次（见 QueryCache）。
 * 栏目页、标签页的各分页要按顺序生成（最后要删掉多出来的旧页），还是一个线程做，只用上 QueryCache。
 * 后台改了内容以后马上生成的那几页不走这些，照旧一页一页生成。
 */
@Service
public class StaticGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(StaticGenerator.class);
    /** 整批生成内容页时，一次从数据库里取多少个内容编号 */
    private static final int ID_BATCH_SIZE = 500;
    /** 整批生成时列表页不限页数 */
    private static final int ALL_PAGES = Integer.MAX_VALUE;
    /** 整批生成内容页时，一个生成线程一次做多少条 */
    private static final int CONTENT_TASK_SIZE = 100;

    private final FrontPages pages;
    private final FrontUrls urls;
    private final StaticStore store;
    private final SiteService siteService;
    private final ContentService contentService;
    private final TagService tagService;
    private final CategoryService categoryService;
    /** 后台改了内容以后，栏目和标签的列表页马上重新生成前几页 */
    private final int quickListPages;
    /** 整批生成内容页的那几个线程 */
    private final ExecutorService contentWorkers;

    public StaticGenerator(FrontPages pages, FrontUrls urls, StaticStore store, SiteService siteService,
            ContentService contentService, TagService tagService, CategoryService categoryService,
            @Value("${cms.quick-list-pages}") int quickListPages,
            @Value("${cms.generate-threads}") int generateThreads,
            @Value("${spring.datasource.hikari.maximum-pool-size:10}") int connectionPoolSize) {
        if (quickListPages < 1) {
            throw new IllegalArgumentException("配置文件里的 cms.quick-list-pages 要填 1 或者更大的数字，现在是 " + quickListPages);
        }
        if (generateThreads < 1 || generateThreads >= connectionPoolSize) {
            throw new IllegalArgumentException("配置文件里的 cms.generate-threads 要填 1 到 " + (connectionPoolSize - 1)
                    + " 之间的数字（要比数据库连接数 " + connectionPoolSize + " 小，给访客和后台留着连接），现在是 "
                    + generateThreads);
        }
        AtomicInteger threadNumber = new AtomicInteger();
        this.contentWorkers = Executors.newFixedThreadPool(generateThreads, runnable -> {
            Thread thread = new Thread(runnable, "generate-content-" + threadNumber.incrementAndGet());
            // 程序要关的时候不用等它做完
            thread.setDaemon(true);
            return thread;
        });
        this.quickListPages = quickListPages;
        this.pages = pages;
        this.urls = urls;
        this.store = store;
        this.siteService = siteService;
        this.contentService = contentService;
        this.tagService = tagService;
        this.categoryService = categoryService;
    }

    @PreDestroy
    public void stop() {
        contentWorkers.shutdownNow();
    }

    /** 准备改这个栏目里的内容。接着对要改的每条内容调用 track，改完以后调用 contentChanged */
    public ContentChange watch(Category category) {
        return new ContentChange(category);
    }

    /**
     * 记下要改（或者刚新增）的一条内容，连同它现在打的标签、关键词，专题内容还有它现在的目录名。
     * 改之前、改之后各调用一次也没关系
     */
    public void track(ContentChange change, long contentId) {
        change.getContentIds().add(contentId);
        tagService.tagsOf(change.getCategory(), contentId).forEach(tag -> change.getTagIds().add(tag.getId()));
        Content content = addWords(change.getWords(), change.getCategory(), contentId);
        if (content != null && content.getFolder() != null) {
            change.getOldFolders().putIfAbsent(contentId, content.getFolder());
        }
    }

    /** 把一条内容的标签名称和关键词里的词加进 words，返回这条内容；内容不存在返回 null */
    private Content addWords(Set<String> words, Category category, long contentId) {
        tagService.tagsOf(category, contentId).forEach(tag -> words.add(tag.getName()));
        Content content = contentService.find(category, contentId);
        if (content != null) {
            words.addAll(SpecialFolder.words(content.getKeywords()));
        }
        return content;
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
        writeHome(pages.openForBatch(site), report);
    }

    /** 生成全部栏目的栏目页（各分页都生成），不生成内容页 */
    public void categoryPages(Site site, GenerateReport report) {
        SiteView view = pages.openForBatch(site);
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
        SiteView view = pages.openForBatch(site);
        Category category = view.find(asked.getId());
        if (category == null) {
            return;
        }
        report.setTotal(listPageCount(category));
        report.setStage("栏目页：" + category.getName());
        writeCategoryPages(view, category, ALL_PAGES, report);
    }

    /** 生成全部栏目的全部内容页，不生成栏目页。单页栏目没有内容页。几个栏目的内容页一起交给生成线程，全部做完才返回 */
    public void contentPages(Site site, GenerateReport report) {
        SiteView view = pages.openForBatch(site);
        long total = 0;
        for (Category category : view.getCategories()) {
            total += contentPageCount(category);
        }
        report.setTotal(total);
        report.setStage("内容页");
        List<Future<?>> tasks = new ArrayList<>();
        for (Category category : view.getCategories()) {
            submitContents(view, category, report, tasks);
        }
        await(tasks, report);
    }

    /** 生成一个栏目的全部内容页，全部做完才返回。栏目已经不在了就什么都不做 */
    public void contentPages(Site site, Category asked, GenerateReport report) {
        SiteView view = pages.openForBatch(site);
        Category category = view.find(asked.getId());
        if (category == null) {
            return;
        }
        report.setTotal(contentPageCount(category));
        report.setStage("内容页：" + category.getName());
        List<Future<?>> tasks = new ArrayList<>();
        submitContents(view, category, report, tasks);
        await(tasks, report);
    }

    /** 生成全部标签页（各分页都生成） */
    public void tagPages(Site site, GenerateReport report) {
        SiteView view = pages.openForBatch(site);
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
        writeNotFound(pages.openForBatch(site), report);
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
        Set<String> words = new LinkedHashSet<>(change.getWords());
        for (long id : change.getContentIds()) {
            addIfPresent(contentIds, contentService.previousPublished(category, id));
            addIfPresent(contentIds, contentService.nextPublished(category, id));
            tagService.tagsOf(category, id).forEach(tag -> tagIds.add(tag.getId()));
            Content content = addWords(words, category, id);
            String oldFolder = change.getOldFolders().get(id);
            if (oldFolder != null && (content == null || !oldFolder.equals(content.getFolder()))) {
                // 专题的目录名改了，或者专题彻底删了：原来那个专题页删掉
                store.deleteFolder(site.getPrefix(),
                        folderOf(urls.specialOf(category.getContentFolder(), oldFolder)));
            }
        }
        for (long id : contentIds) {
            writeContent(view, category, id, report);
        }
        writeSpecialsUsing(view, category, words, report);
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

    /**
     * 栏目里的内容变了以后，把聚了它的专题页重新生成：调用这个栏目（或者它的上级栏目）的专题栏目里，
     * 关键词含有 words 中任意一个词的已发布专题。words 是这些内容改动前后的标签名称和关键词
     */
    private void writeSpecialsUsing(SiteView view, Category category, Set<String> words, GenerateReport report) {
        for (Category special : view.getCategories()) {
            if (!categoryService.isSpecial(special)) {
                continue;
            }
            int sourceId = special.getSourceCategoryId();
            boolean uses = sourceId == category.getId()
                    || category.getParent() != null && sourceId == category.getParent().getId();
            if (!uses) {
                continue;
            }
            for (long id : contentService.publishedIdsByKeywords(special, words)) {
                writeContent(view, special, id, report);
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

    /** 把一个栏目的内容页分成一段一段（每段 CONTENT_TASK_SIZE 条）交给生成线程，交出去的放进 tasks。单页栏目没有内容页 */
    private void submitContents(SiteView view, Category category, GenerateReport report, List<Future<?>> tasks) {
        if (categoryService.isSinglePage(category)) {
            return;
        }
        long afterId = 0;
        while (true) {
            List<Long> ids = contentService.publishedIdsAfter(category, afterId, CONTENT_TASK_SIZE);
            if (ids.isEmpty()) {
                return;
            }
            tasks.add(contentWorkers.submit(() -> writeContentBatch(view, category, ids, report)));
            afterId = ids.get(ids.size() - 1);
        }
    }

    /**
     * 等交给生成线程的都做完。页面出的错线程自己记进报告了，这里收到的是线程本身出的错（比如内存不够），也记进去。
     * 等的时候被打断（程序要关了）就把还没做的都取消
     */
    private void await(List<Future<?>> tasks, GenerateReport report) {
        for (Future<?> task : tasks) {
            try {
                task.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                tasks.forEach(other -> other.cancel(true));
                throw new IllegalStateException("生成内容页的时候程序被打断了", e);
            } catch (ExecutionException e) {
                LOGGER.error("生成内容页的线程出错", e.getCause());
                report.failed("", "程序出错，" + e.getCause());
            }
        }
    }

    /**
     * 生成线程做的一段：这一段的数据一次备好，再一页一页拼、写文件。备数据出错（比如内容模板不在了）这一段都不生成。
     * 专题页按目录名放、数量少，照一页一页的办法生成
     */
    private void writeContentBatch(SiteView view, Category category, List<Long> ids, GenerateReport report) {
        report.setStage("内容页：" + category.getName());
        if (categoryService.isSpecial(category)) {
            ids.forEach(id -> writeContent(view, category, id, report));
            return;
        }
        ContentPageBatch batch;
        try {
            batch = pages.prepareContents(view, category, ids);
        } catch (RuntimeException e) {
            fail(report, urls.category(category), e);
            return;
        }
        for (long id : ids) {
            String url = urls.contentOf(category.getContentFolder(), id);
            try {
                String html = pages.content(view, batch, id);
                if (html == null) {
                    store.delete(view.getSite().getPrefix(), FrontUrls.fileOf(url));
                } else {
                    write(view, url, html, report);
                }
            } catch (RuntimeException e) {
                fail(report, url, e);
            }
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

    /**
     * 一个专题的页面，放在它目录名的文件夹里。不是已发布状态，就把那个文件夹删掉；
     * 专题已经不存在了什么都不做（原来的页面在 refreshAfterChange 里按改动前的目录名删）
     */
    private void writeSpecial(SiteView view, Category category, long id, GenerateReport report) {
        Content content = contentService.find(category, id);
        if (content == null) {
            return;
        }
        if (content.getFolder() == null) {
            report.failed(urls.category(category), "专题「" + content.getTitle() + "」没有目录名，请打开它重新保存");
            return;
        }
        String url = urls.content(content);
        try {
            String html = pages.content(view, category, id, true);
            if (html == null) {
                store.deleteFolder(view.getSite().getPrefix(), folderOf(url));
            } else {
                write(view, url, html, report);
            }
        } catch (RuntimeException e) {
            fail(report, url, e);
        }
    }

    /** 一条内容的页面。内容不存在或者不是已发布状态，就把它的文件删掉。专题栏目里的内容是专题页 */
    private void writeContent(SiteView view, Category category, long id, GenerateReport report) {
        if (categoryService.isSpecial(category)) {
            writeSpecial(view, category, id, report);
            return;
        }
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
