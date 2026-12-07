package com.kaifa.cms.sitepack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 导出默认站点：从开发库里把默认站点（127.0.0.1）整个导出，放进程序文件夹里的 default-site，
 * 跟着程序拷到新服务器，新装的程序第一次启动时由 DefaultSiteInstaller 装好。和 WordPress 整站迁移一样，一个包里什么都有：
 * 站点设置、栏目、内容、标签、附件登记、友情链接（数据库里的），模板（template/），
 * 样式文件夹里的样式、脚本、模板图片、字体、logo（theme/），发文章时上传的图片和附件（upload/）。
 * 生成好的页面不导（装好后重新生成），访问统计不导（新站点从零统计），前台统计脚本程序自带。
 * 用的就是「站点管理」里的整站导出，导出的包原样放出来，所以以后站点加了什么，只要整站导出里加上，这里自动跟着有。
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
                        "开发库里没有域名是 " + DefaultSiteInstaller.DOMAIN + " 的站点，导不出默认站点"));
        List<String> skipped = new ArrayList<>();
        Path zip = packageService.exportSite(site.getId(), skipped);
        try {
            packageZip.extractAll(zip, folder);
        } finally {
            Files.deleteIfExists(zip);
        }
        System.out.println("默认站点已导出到 " + folder.toAbsolutePath());
        if (!skipped.isEmpty()) {
            System.out.println();
            System.out.println("下面这些文件名字或格式不合规则，没有导出（样式文件夹里的文件名只能用小写字母、数字、点、"
                    + "下划线、短横线，格式只能是 css、js、图片、字体）：");
            skipped.forEach(file -> System.out.println("  " + file));
        }
        System.exit(SpringApplication.exit(context, () -> 0));
    }
}
