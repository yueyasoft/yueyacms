package com.kaifa.cms.sitepack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 导出默认站点：从开发库里把默认站点（127.0.0.1）现在的栏目、内容、标签、友情链接这些数据导出成文件，
 * 放进程序文件夹里的 default-site，跟着程序拷到新服务器，新装的程序第一次启动时由 DefaultSiteInstaller 写进数据库。
 * 和 Django 的 dumpdata / loaddata 一样。模板、样式本来就在 template/127.0.0.1、jingtai/127.0.0.1，不用导。
 * 只在启动时带了 --cms.export-default-site=文件夹 才会做（导出默认站点.bat 就是这样运行的），
 * 做完程序就退出，不开网站端口。和平时启动一样，开发库要是还没升到这个版本，先自动升级再导出，
 * 不然导出的数据和这个版本的程序对不上。
 */
@Component
@ConditionalOnProperty("cms.export-default-site")
public class DefaultSiteExporter implements CommandLineRunner {

    private final SiteService siteService;
    private final SitePackageService packageService;
    private final SitePackageZip packageZip;
    private final ConfigurableApplicationContext context;
    private final Path folder;

    public DefaultSiteExporter(SiteService siteService, SitePackageService packageService,
            SitePackageZip packageZip, ConfigurableApplicationContext context,
            @Value("${cms.export-default-site}") String folder) {
        this.siteService = siteService;
        this.packageService = packageService;
        this.packageZip = packageZip;
        this.context = context;
        this.folder = Path.of(folder);
    }

    @Override
    public void run(String... args) throws IOException {
        Site site = siteService.listBrief().stream()
                .filter(item -> DefaultSiteInstaller.DOMAIN.equals(item.getDomain()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "开发库里没有域名是 " + DefaultSiteInstaller.DOMAIN + " 的站点，导不出默认站点的数据"));
        Path zip = packageService.exportSite(site.getId());
        try {
            packageZip.extractData(zip, folder);
        } finally {
            Files.deleteIfExists(zip);
        }
        System.out.println("默认站点的数据已导出到 " + folder.toAbsolutePath());
        System.exit(SpringApplication.exit(context, () -> 0));
    }
}
