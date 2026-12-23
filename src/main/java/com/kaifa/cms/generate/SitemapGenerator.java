package com.kaifa.cms.generate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.item.ContentRef;
import com.kaifa.cms.content.item.ContentService;
import com.kaifa.cms.content.tag.Tag;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.front.FrontPages;
import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.front.SiteView;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.system.https.CertStore;
import com.kaifa.cms.system.https.HttpsServer;
import com.kaifa.cms.system.site.Site;

/**
 * 生成网站地图：给搜索引擎看的网址清单，只在后台点「生成地图」时生成，发布内容时不动它。
 * 写出来的文件：站点静态文件夹里的 sitemap 文件夹下，1.xml、2.xml……是网址清单（一个文件最多 5 万条，
 * 这是网站地图标准规定的上限），index.xml 是总目录，列着各个清单文件；
 * 站点静态文件夹根目录下的 robots.txt，把每个清单文件的地址各写一行。
 * 清单里放：首页、全部栏目的第一页、已发布的内容页（带发布日期）、标签页。
 * 网址要写完整的：站点有证书就用 https，没有用 http。
 */
@Service
public class SitemapGenerator {

    /** 网站地图标准规定：一个清单文件最多这么多条网址 */
    static final int URLS_PER_FILE = 50000;
    /** 一次从数据库里取多少条内容 */
    private static final int BATCH_SIZE = 5000;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final String XML_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";
    private static final String XMLNS = " xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"";

    private final FrontPages pages;
    private final FrontUrls urls;
    private final StaticStore store;
    private final ContentService contentService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CertStore certStore;
    private final HttpsServer httpsServer;

    public SitemapGenerator(FrontPages pages, FrontUrls urls, StaticStore store, ContentService contentService,
            CategoryService categoryService, TagService tagService, CertStore certStore,
            HttpsServer httpsServer) {
        this.pages = pages;
        this.urls = urls;
        this.store = store;
        this.contentService = contentService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.certStore = certStore;
        this.httpsServer = httpsServer;
    }

    /** 这个站点能不能生成地图：地图里要写完整网址，站点得先填好域名 */
    public boolean ready(Site site) {
        return site.getDomain() != null && !site.getDomain().isBlank();
    }

    /** 生成一个站点的网站地图和 robots.txt */
    public void site(Site site, GenerateReport report) {
        SiteView view = pages.open(site);
        List<Tag> tags = tagService.all(site.getId());
        long urlCount = 1 + view.getCategories().size() + tags.size();
        for (Category category : view.getCategories()) {
            if (!categoryService.isSinglePage(category)) {
                urlCount += contentService.countPublished(category);
            }
        }
        // 清单文件的个数，再加上总目录和 robots.txt
        report.setTotal((urlCount + URLS_PER_FILE - 1) / URLS_PER_FILE + 2);

        Files files = new Files(site.getPrefix(), address(site), report);
        report.setStage("首页和栏目");
        files.add(urls.home(), null);
        for (Category category : view.getCategories()) {
            files.add(urls.category(category), null);
        }
        for (Category category : view.getCategories()) {
            if (categoryService.isSinglePage(category)) {
                continue;
            }
            report.setStage("内容：" + category.getName());
            addContents(files, category);
        }
        report.setStage("标签");
        for (Tag tag : tags) {
            files.add(urls.tag(tag), null);
        }
        files.finish();
    }

    private void addContents(Files files, Category category) {
        long afterId = 0;
        while (true) {
            List<ContentRef> refs = contentService.publishedRefsAfter(category, afterId, BATCH_SIZE);
            if (refs.isEmpty()) {
                return;
            }
            for (ContentRef ref : refs) {
                String url = ref.getFolder() == null
                        ? urls.contentOf(category.getContentFolder(), ref.getContentId())
                        : urls.specialOf(category.getContentFolder(), ref.getFolder());
                files.add(url, ref.getPublishAt());
            }
            afterId = refs.get(refs.size() - 1).getContentId();
        }
    }

    /** 站点网址的开头：https://域名 或 http://域名，端口不是默认的才带上 */
    private String address(Site site) {
        boolean https = certStore.exists(site.getDomain());
        int port = https ? httpsServer.getHttpsPort() : httpsServer.getHttpPort();
        boolean defaultPort = port == (https ? 443 : 80);
        return (https ? "https://" : "http://") + site.getDomain() + (defaultPort ? "" : ":" + port);
    }

    /** 一次生成当中正在写的那些文件：网址一条一条加进来，攒满一个清单文件就写出去 */
    private final class Files {
        private final String siteFolder;
        private final String address;
        private final GenerateReport report;
        private final StringBuilder current = new StringBuilder();
        private int currentCount;
        private int fileCount;

        private Files(String siteFolder, String address, GenerateReport report) {
            this.siteFolder = siteFolder;
            this.address = address;
            this.report = report;
        }

        /** 加一条网址。url 是站内的网址（从 / 开头），publishAt 是发布时间，没有就传 null */
        private void add(String url, LocalDateTime publishAt) {
            current.append("<url><loc>").append(address).append(url).append("</loc>");
            if (publishAt != null) {
                current.append("<lastmod>").append(publishAt.format(DAY)).append("</lastmod>");
            }
            current.append("</url>\n");
            currentCount++;
            if (currentCount >= URLS_PER_FILE) {
                flush();
            }
        }

        /** 把攒着的网址写成一个清单文件 */
        private void flush() {
            if (currentCount == 0) {
                return;
            }
            fileCount++;
            write(urls.sitemapFile(fileCount), XML_HEAD + "<urlset" + XMLNS + ">\n" + current + "</urlset>\n");
            current.setLength(0);
            currentCount = 0;
        }

        /** 网址都加完了：写最后一个清单文件、总目录、robots.txt，再把上次留下的、这次已经多出来的清单文件删掉 */
        private void finish() {
            flush();
            report.setStage("总目录和 robots.txt");
            StringBuilder index = new StringBuilder(XML_HEAD).append("<sitemapindex").append(XMLNS).append(">\n");
            StringBuilder robots = new StringBuilder("User-agent: *\nAllow: /\n\n");
            Set<String> written = new HashSet<>();
            for (int number = 1; number <= fileCount; number++) {
                String url = urls.sitemapFile(number);
                written.add(FrontUrls.fileOf(url));
                index.append("<sitemap><loc>").append(address).append(url).append("</loc></sitemap>\n");
                robots.append("Sitemap: ").append(address).append(url).append('\n');
            }
            index.append("</sitemapindex>\n");
            write(urls.sitemapIndex(), index.toString());
            written.add(FrontUrls.fileOf(urls.sitemapIndex()));
            write(urls.robots(), robots.toString());
            for (String file : store.listFiles(siteFolder, FrontUrls.SITEMAP_FOLDER)) {
                if (!written.contains(file)) {
                    store.delete(siteFolder, file);
                }
            }
        }

        private void write(String url, String text) {
            store.writeText(siteFolder, FrontUrls.fileOf(url), text);
            report.wrote();
        }
    }
}
