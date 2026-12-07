package com.kaifa.cms.sitepack;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.kaifa.cms.generate.GenerateJobs;
import com.kaifa.cms.generate.SitemapGenerator;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 程序第一次启动时装好默认站点（我们自己的官网），和帝国、WordPress 装好就自带一个站点一样：
 * 模板、样式、图片这些文件拷程序时已经放在 template/127.0.0.1、jingtai/127.0.0.1 里了，
 * 栏目和内容这些数据在程序文件夹的 default-site 里（在开发电脑上用 导出默认站点.bat 导出的，见 DefaultSiteExporter），
 * 这里把它们写进数据库，再把网页生成一遍。没有这个文件夹时只建一个空的默认站点。
 * 只在全新安装时做一次：默认站点还没有域名、也没有栏目。装好以后它的域名就是 127.0.0.1，以后启动不会再装，
 * 改了、删了栏目也不会再冒出来；老数据库换新包也不会装。
 */
@Component
public class DefaultSiteInstaller {

    /** 默认站点的名字：它的数据表、模板文件夹、静态文件夹都用这个名字 */
    public static final String DOMAIN = "127.0.0.1";

    private static final Logger log = LoggerFactory.getLogger(DefaultSiteInstaller.class);

    private final SiteService siteService;
    private final SitePackageService packageService;
    private final SitePackageZip packageZip;
    private final GenerateJobs jobs;
    private final StaticGenerator generator;
    private final SitemapGenerator sitemap;
    /** 程序文件夹里默认站点数据的文件夹（default-site），里面的文件和整站数据包里的一样（site.json、content/、data/） */
    private final Path dataFolder;

    public DefaultSiteInstaller(SiteService siteService, SitePackageService packageService,
            SitePackageZip packageZip, GenerateJobs jobs, StaticGenerator generator, SitemapGenerator sitemap,
            @Value("${cms.default-site-dir}") String dataFolder) {
        this.dataFolder = Path.of(dataFolder);
        this.siteService = siteService;
        this.packageService = packageService;
        this.packageZip = packageZip;
        this.jobs = jobs;
        this.generator = generator;
        this.sitemap = sitemap;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void installOnFirstStart() {
        Site site = siteService.list().stream()
                .filter(Site::isDefaultSite)
                .findFirst()
                .orElse(null);
        if (site == null || site.getDomain() != null || site.getCategoryCount() > 0) {
            return;
        }
        log.info("全新安装：正在装默认站点 {}", DOMAIN);
        site.setDomain(DOMAIN);
        siteService.save(site);
        Site installed = siteService.find(site.getId());
        if (Files.isDirectory(dataFolder)) {
            packageService.install(installed, packageZip.read(packageZip.readDataFolder(dataFolder)));
        } else {
            log.warn("没有找到默认站点的数据文件夹 {}，只建了一个空的默认站点", dataFolder.toAbsolutePath());
        }
        jobs.start("安装默认站点", report -> {
            generator.home(installed, report);
            generator.categoryPages(installed, report);
            generator.contentPages(installed, report);
            generator.tagPages(installed, report);
            generator.notFound(installed, report);
            sitemap.site(installed, report);
        });
    }
}
