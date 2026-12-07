package com.kaifa.cms.sitepack;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.system.log.OperateLogService;

/**
 * 后台站点管理里的"导出、导入"：按钮在站点列表的每一行上。
 * 导出是把这一行的站点全部数据下载成一个 zip 文件；导入是把这样一个文件传上来，导进这一行的站点。
 * 因为这个站点的数据和别的站点分得开（它的数据表、模板文件夹、静态文件夹都以域名命名），
 * 所以可以在当前账号能管到的任何一行上操作，不要求用那个站点的域名打开后台。
 */
@Controller
@RequestMapping("/admin/site/{siteId}/package")
@RequireMenu(SitePackageController.MENU)
public class SitePackageController {

    /** 归在站点管理菜单下 */
    static final String MENU = "site";

    private static final String REDIRECT_SITES = "redirect:/admin/site";
    /** 上传的包最大多少 */
    private static final int MAX_UPLOAD_MB = 2048;

    private final SitePackageService packageService;
    private final OperateLogService operateLog;

    public SitePackageController(SitePackageService packageService, OperateLogService operateLog) {
        this.packageService = packageService;
        this.operateLog = operateLog;
    }

    @GetMapping("/export")
    public Object exportSite(@PathVariable int siteId, RedirectAttributes redirect) {
        Path zip;
        String fileName;
        try {
            zip = packageService.exportSite(siteId);
            fileName = packageService.fileName(siteId);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return REDIRECT_SITES;
        }
        try {
            long size = Files.size(zip);
            operateLog.record(MENU, "导出整站数据", fileName);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(fileName).build().toString())
                    .contentLength(size)
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(new InputStreamResource(deletingStream(zip)));
        } catch (IOException e) {
            StringUtils.deleteQuietly(zip);
            redirect.addFlashAttribute("error", "生成导出文件失败，请重试");
            return REDIRECT_SITES;
        }
    }

    @PostMapping("/import")
    public String importSite(@PathVariable int siteId,
            @RequestParam(required = false) MultipartFile file, RedirectAttributes redirect) {
        Path temp = null;
        try {
            if (file == null || file.isEmpty()) {
                throw new BusinessException("请选择要导入的 zip 文件");
            }
            if (file.getSize() > MAX_UPLOAD_MB * 1024L * 1024) {
                throw new BusinessException("文件不能超过 " + MAX_UPLOAD_MB + "MB");
            }
            temp = Files.createTempFile("cms-site-import-", ".zip");
            file.transferTo(temp);
            int count = packageService.importSite(siteId, temp);
            operateLog.record(MENU, "导入整站数据",
                    file.getOriginalFilename() + "，建了 " + count + " 个栏目");
            redirect.addFlashAttribute("message", "导入好了，站点原有的内容已经换成包里的：建了 " + count
                    + " 个栏目，内容、上传的文件和样式也放好了。"
                    + "要让网站上看到，请到「生成静态」把首页、栏目、内容、标签、404页面各生成一次");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            redirect.addFlashAttribute("error", "读取上传的文件失败，请重试");
        } finally {
            StringUtils.deleteQuietly(temp);
        }
        return REDIRECT_SITES;
    }

    /** 下载完关掉的时候顺带把临时文件删掉 */
    private InputStream deletingStream(Path path) throws IOException {
        InputStream in = Files.newInputStream(path);
        return new FilterInputStream(in) {
            @Override
            public void close() throws IOException {
                try {
                    super.close();
                } finally {
                    StringUtils.deleteQuietly(path);
                }
            }
        };
    }
}
