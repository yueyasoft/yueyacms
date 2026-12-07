package com.kaifa.cms.front;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 访客能读到的文件只走这一条路：访客用哪个域名来的，就到静态目录里那个站点的文件夹下找和网址同名的文件，
 * 找到就原样发出去。页面（首页、栏目页、内容页、标签页）、上传的图片和附件、站点的样式、前台的脚本、
 * 网站地图都是这样。
 * 文件不存在就是不存在，绝不临时去查数据库拼一个页面出来。
 */
@Controller
public class StaticFileController {

    private static final MediaType HTML = new MediaType("text", "html", StandardCharsets.UTF_8);

    private final CurrentSite currentSite;
    private final SiteService siteService;
    private final StaticStore store;
    private final FrontUrls frontUrls;

    public StaticFileController(CurrentSite currentSite, SiteService siteService, StaticStore store,
            FrontUrls frontUrls) {
        this.currentSite = currentSite;
        this.siteService = siteService;
        this.store = store;
        this.frontUrls = frontUrls;
    }

    /** 页面。站点不存在或已停用时，页面一律当作不存在 */
    @GetMapping({ FrontUrls.HOME_PATTERN, FrontUrls.CATEGORY_SLASH_PATTERN, FrontUrls.CATEGORY_PAGE_PATTERN,
            FrontUrls.SUB_CATEGORY_SLASH_PATTERN, FrontUrls.SUB_CATEGORY_PAGE_PATTERN,
            FrontUrls.CONTENT_PATTERN, FrontUrls.TAG_PATTERN, FrontUrls.TAG_PAGE_PATTERN })
    public ResponseEntity<Resource> page(HttpServletRequest request) {
        Site site = siteService.findEnabled(currentSite.getId());
        if (site == null) {
            throw notFound();
        }
        return send(store.find(site.getPrefix(), fileOf(request)), HTML);
    }

    /**
     * 上传的图片和附件、前台的脚本。只在访问的域名对应的那个站点的文件夹里找，别的站点的读不到。
     * 停用的站点也照发：后台里看图、预览内容时要用。
     */
    @GetMapping({ FrontUrls.UPLOAD_PATTERN, FrontUrls.ASSET_PATTERN })
    public ResponseEntity<Resource> asset(HttpServletRequest request) {
        Site site = siteService.find(currentSite.getId());
        if (site == null) {
            throw notFound();
        }
        return send(store.find(site.getPrefix(), fileOf(request)), null);
    }

    /** 站点样式文件夹里的东西：样式、脚本、模板用的图片和字体。别的格式的文件就算放在里面也不发 */
    @GetMapping({ FrontUrls.THEME_PATTERN, FrontUrls.THEME_PATTERN_2, FrontUrls.THEME_PATTERN_3 })
    public ResponseEntity<Resource> theme(HttpServletRequest request) {
        Site site = siteService.find(currentSite.getId());
        String file = fileOf(request);
        if (site == null || !ThemeFiles.accepts(file)) {
            throw notFound();
        }
        return send(store.find(site.getPrefix(), file), null);
    }

    /** 网站地图和 robots.txt，是后台点「生成地图」写出来的文件。站点不存在或已停用时当作不存在 */
    @GetMapping({ FrontUrls.SITEMAP_PATTERN, FrontUrls.ROBOTS_PATTERN })
    public ResponseEntity<Resource> sitemap(HttpServletRequest request) {
        Site site = siteService.findEnabled(currentSite.getId());
        if (site == null) {
            throw notFound();
        }
        return send(store.find(site.getPrefix(), fileOf(request)), null);
    }

    /** 栏目网址末尾少了斜杠时，转到带斜杠的标准网址 */
    @GetMapping(FrontUrls.CATEGORY_PATTERN)
    public String categoryWithoutSlash(@PathVariable String code) {
        return "redirect:" + frontUrls.category(code);
    }

    /** 下级栏目的网址末尾少了斜杠时，转到带斜杠的标准网址 */
    @GetMapping(FrontUrls.SUB_CATEGORY_PATTERN)
    public String subCategoryWithoutSlash(@PathVariable String code, @PathVariable String sub) {
        return "redirect:" + frontUrls.category(code + "/" + sub);
    }

    /** 网址对应的文件在站点静态文件夹里的位置 */
    private String fileOf(HttpServletRequest request) {
        return FrontUrls.fileOf(request.getRequestURI().substring(request.getContextPath().length()));
    }

    /**
     * 把文件发出去。type 是内容类型，传 null 就按文件的扩展名定。
     * 带上文件的修改时间，浏览器手里的那份没过期时就不用重新下载。
     */
    private ResponseEntity<Resource> send(Path file, MediaType type) {
        if (file == null) {
            throw notFound();
        }
        Resource resource = new FileSystemResource(file);
        try {
            return ResponseEntity.ok()
                    .contentType(type != null ? type : typeOf(resource))
                    .lastModified(Files.getLastModifiedTime(file).toMillis())
                    .body(resource);
        } catch (IOException e) {
            // 刚找到又读不到，多半是正好被删掉了
            throw notFound();
        }
    }

    /** 按扩展名定内容类型；文字类的（样式、脚本）注明是 UTF-8，认不出来的当作普通文件下载 */
    private MediaType typeOf(Resource resource) {
        MediaType type = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
        boolean text = "text".equals(type.getType()) || "javascript".equals(type.getSubtype());
        return text ? new MediaType(type, StandardCharsets.UTF_8) : type;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
