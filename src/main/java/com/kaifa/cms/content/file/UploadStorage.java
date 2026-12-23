package com.kaifa.cms.content.file;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteMapper;

/**
 * 上传文件的存放：存到哪里、叫什么名字、对应什么网址。
 * 文件存在所属站点的静态文件夹里：静态目录/域名/upload/年月/32位名字.扩展名，网址是 /upload/年月/32位名字.扩展名。
 */
@Component
public class UploadStorage {

    /** 上传文件的网址都以它开头 */
    public static final String URL_PREFIX = "/upload/";

    private static final DateTimeFormatter MONTH_FOLDER = DateTimeFormatter.ofPattern("yyyyMM");
    /** 本程序存下的图片的网址样子：/upload/年月/32位名字.扩展名 */
    private static final Pattern STORED_IMAGE_PATH = Pattern.compile(
            Pattern.quote(URL_PREFIX) + "\\d{6}/[0-9a-f]{32}\\.(jpg|png|gif|webp)");
    /** 本程序存下的任何文件（图片和附件）的网址样子 */
    private static final Pattern STORED_PATH = Pattern.compile(
            Pattern.quote(URL_PREFIX) + "\\d{6}/[0-9a-f]{32}\\.[a-z0-9]{1,5}");

    private final StaticStore store;
    private final SiteMapper siteMapper;

    public UploadStorage(StaticStore store, SiteMapper siteMapper) {
        this.store = store;
        this.siteMapper = siteMapper;
    }

    /** 把文件内容存进这个站点当月的文件夹，名字由程序随机生成，返回它的网址（以 /upload/ 开头） */
    public String save(int siteId, byte[] data, String extension) {
        String path = newPath(extension);
        store.write(siteFolder(siteId), FrontUrls.fileOf(path), data);
        return path;
    }

    /** 同上，内容一路读一路存，不整个放进内存。大文件用 */
    public String save(int siteId, InputStream data, String extension) {
        String path = newPath(extension);
        store.write(siteFolder(siteId), FrontUrls.fileOf(path), data);
        return path;
    }

    private String newPath(String extension) {
        String folder = LocalDate.now().format(MONTH_FOLDER);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        return URL_PREFIX + folder + "/" + fileName;
    }

    /** 从一段文字（比如正文）里找出所有本程序存下的文件（图片和附件）的网址，不重复 */
    public List<String> findStoredPaths(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        return STORED_PATH.matcher(text).results().map(MatchResult::group).distinct().toList();
    }

    /** 判断一个网址是不是本程序存下的文件（图片或附件） */
    public boolean isStoredPath(String path) {
        return path != null && STORED_PATH.matcher(path).matches();
    }

    /** 判断站点文件夹里的这个位置（例如 upload/202612/xxxx.png）是不是本程序存下的文件。导出、导入站点数据包时用 */
    public static boolean isStoredFile(String sitePath) {
        return sitePath != null && sitePath.startsWith("upload/")
                && STORED_PATH.matcher(URL_PREFIX + sitePath.substring("upload/".length())).matches();
    }

    /** 判断一个网址是不是本程序存下的图片 */
    public boolean isStoredImagePath(String path) {
        return path != null && STORED_IMAGE_PATH.matcher(path).matches();
    }

    /** 从硬盘上删掉这个站点的一个上传文件，path 是它的网址。文件本来就不在了也算成功 */
    public void delete(int siteId, String path) {
        if (!isStoredPath(path)) {
            throw new IllegalArgumentException("不是本程序存下的文件：" + path);
        }
        store.delete(siteFolder(siteId), FrontUrls.fileOf(path));
    }

    /** 站点的静态文件夹的名字，就是站点的前缀（域名） */
    private String siteFolder(int siteId) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException("站点不存在，可能已被删除");
        }
        return site.getPrefix();
    }
}
