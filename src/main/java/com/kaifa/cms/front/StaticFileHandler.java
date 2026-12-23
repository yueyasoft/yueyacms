package com.kaifa.cms.front;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpRequestHandler;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.util.UriUtils;

import com.kaifa.cms.system.site.CurrentSite;
import com.kaifa.cms.system.site.SiteCache;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 访客能读到的文件只走这一条路：访客用哪个域名来的，就到静态目录里那个站点的文件夹下找和网址同名的文件，
 * 找到就原样发出去。站点文件夹里任意位置、任意名字的文件都能读（页面、图片、安装包、压缩包……），
 * 做法和 nginx 的 root 一样：网址以斜杠结尾发那个文件夹里的 index.html；网址是个文件夹却没带斜杠，转到带斜杠的；
 * 不列文件夹里有什么；名字以点开头的文件和文件夹不发。
 * 内容类型按扩展名定（Spring 自带的 mime.types），认不出来的按普通文件（application/octet-stream）发，浏览器会存成文件。
 * 支持断点续传（Range）和"没变就不重发"（ETag、Last-Modified）。
 * 文件不存在就是不存在，绝不临时去查数据库拼一个页面出来。整个过程不查数据库。
 * 程序自己的地址（后台、接口、搜索、计数）排在它前面，轮不到这里。
 */
@Component
public class StaticFileHandler implements HttpRequestHandler {

    /** 站点停用以后还照发的几个文件夹：后台里看图、预览内容时要用 */
    private static final List<String> ALWAYS_OPEN = List.of("/upload/", "/assets/", "/theme/");
    /** 只有这一个以点开头的文件夹可以读：申请证书、各种验证都把文件放在它里面 */
    private static final String WELL_KNOWN = ".well-known";
    private static final String FOLDER_FILE = "index.html";

    private final CurrentSite currentSite;
    private final SiteCache siteCache;
    private final StaticStore store;
    private final FileSender sender;

    public StaticFileHandler(CurrentSite currentSite, SiteCache siteCache, StaticStore store, FileSender sender) {
        this.currentSite = currentSite;
        this.siteCache = siteCache;
        this.store = store;
        this.sender = sender;
    }

    @Override
    public void handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        boolean head = "HEAD".equals(request.getMethod());
        if (!head && !"GET".equals(request.getMethod())) {
            response.setHeader(HttpHeaders.ALLOW, "GET, HEAD");
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        String url = request.getRequestURI().substring(request.getContextPath().length());
        Path file = fileOf(url);
        BasicFileAttributes attributes = file == null ? null : attributesOf(file);
        if (attributes == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (attributes.isDirectory()) {
            String query = request.getQueryString();
            response.setStatus(HttpServletResponse.SC_MOVED_PERMANENTLY);
            response.setHeader(HttpHeaders.LOCATION, request.getRequestURI() + "/" + (query == null ? "" : "?" + query));
            return;
        }
        if (!attributes.isRegularFile()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        long size = attributes.size();
        long modified = attributes.lastModifiedTime().toMillis();
        // 和 nginx 一样：修改时间-大小
        String etag = "\"" + Long.toHexString(modified) + "-" + Long.toHexString(size) + "\"";
        if (new ServletWebRequest(request, response).checkNotModified(etag, modified)) {
            return;
        }
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setContentType(typeOf(file).toString());
        long start = 0;
        long length = size;
        String range = request.getHeader(HttpHeaders.RANGE);
        if (range != null && !head && rangeStillValid(request, etag, modified)) {
            try {
                List<HttpRange> ranges = HttpRange.parseRanges(range);
                // 一次要好几段的不拆，整个文件发过去（标准允许）
                if (ranges.size() == 1) {
                    start = ranges.get(0).getRangeStart(size);
                    long end = ranges.get(0).getRangeEnd(size);
                    length = end - start + 1;
                    response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
                    response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + size);
                }
            } catch (IllegalArgumentException e) {
                response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + size);
                response.setContentLength(0);
                return;
            }
        }
        response.setContentLengthLong(length);
        if (!head && length > 0) {
            sender.send(request, response, file, start, length);
        }
    }

    /**
     * 网址对应的是硬盘上哪个文件（或文件夹）。站点不存在、站点停用、网址写得不合规则都返回 null。
     * 网址的每一段都检查过，所以拼出来的位置不可能跑到站点文件夹外面去。
     */
    private Path fileOf(String url) {
        SiteCache.Entry site = siteCache.byId(currentSite.getId());
        if (site == null || !url.startsWith("/")) {
            return null;
        }
        String decoded;
        try {
            decoded = UriUtils.decode(url, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!site.enabled() && ALWAYS_OPEN.stream().noneMatch(decoded::startsWith)) {
            return null;
        }
        String relative = decoded.endsWith("/") ? decoded.substring(1) + FOLDER_FILE : decoded.substring(1);
        for (String segment : relative.split("/", -1)) {
            if (!safeSegment(segment)) {
                return null;
            }
        }
        try {
            return store.getRoot().resolve(site.prefix()).resolve(relative);
        } catch (InvalidPathException e) {
            return null;
        }
    }

    /**
     * 网址里的一段（一个文件夹名或文件名）能不能用。不收的：空的、以点开头的（.. 也在里面）、
     * 带反斜杠、冒号、控制字符的、以点或空格结尾的（Windows 会把它当成另一个名字）。
     */
    private boolean safeSegment(String segment) {
        if (segment.isEmpty() || segment.endsWith(".") || segment.endsWith(" ")) {
            return false;
        }
        if (segment.startsWith(".") && !segment.equals(WELL_KNOWN)) {
            return false;
        }
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c < ' ' || c == '\\' || c == ':' || c == 127) {
                return false;
            }
        }
        return true;
    }

    /** 文件的大小、修改时间这些；不存在返回 null */
    private BasicFileAttributes attributesOf(Path file) {
        try {
            return Files.readAttributes(file, BasicFileAttributes.class);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * 续传时浏览器会带上它手里那半个文件的标记（If-Range）：文件没变才接着发后半段，变了就从头整个重发。
     * 没带这个标记就直接按 Range 发。
     */
    private boolean rangeStillValid(HttpServletRequest request, String etag, long modified) {
        String ifRange = request.getHeader(HttpHeaders.IF_RANGE);
        if (ifRange == null) {
            return true;
        }
        if (ifRange.startsWith("\"") || ifRange.startsWith("W/")) {
            return ifRange.equals(etag);
        }
        try {
            return request.getDateHeader(HttpHeaders.IF_RANGE) == modified / 1000 * 1000;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** 按扩展名定内容类型；文字类的（网页、样式、脚本）注明是 UTF-8，认不出来的按普通文件发 */
    private MediaType typeOf(Path file) {
        MediaType type = MediaTypeFactory.getMediaType(file.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        boolean text = "text".equals(type.getType()) || "javascript".equals(type.getSubtype());
        return text ? new MediaType(type, StandardCharsets.UTF_8) : type;
    }
}
