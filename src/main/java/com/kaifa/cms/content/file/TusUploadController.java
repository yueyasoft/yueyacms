package com.kaifa.cms.content.file;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import me.desair.tus.server.TusFileUploadService;
import me.desair.tus.server.exception.TusException;
import me.desair.tus.server.upload.UploadInfo;

/**
 * 后台上传附件（供人下载的文件），大文件也走这里。用的是 tus 断点续传协议（tus.io），
 * 服务端是 tus-java-server，浏览器端是官方的 tus-js-client：文件边传边写到硬盘上的临时文件夹，不进内存；
 * 网络断了、浏览器关了，再选同一个文件会接着上次传到的地方继续。
 * 传完以后浏览器再调一次「收下」：把文件放进站点的 upload 文件夹，并在文件管理里登记。
 */
@RestController
@RequireMenu(UploadController.MENU)
public class TusUploadController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TusUploadController.class);
    /** tus 协议的地址。新建一个上传是它本身，每个上传自己的地址是它后面再接一段编号 */
    static final String TUS_PATH = "/admin/upload/tus";
    /** 浏览器把文件名放在这个头里：filename 文件名的base64, filetype 类型的base64 */
    private static final String METADATA_HEADER = "Upload-Metadata";
    private static final String METADATA_FILE_NAME = "filename";
    /** 传了一半就不传了的文件留多久，过了就删 */
    private static final long EXPIRE_MILLIS = 24L * 60 * 60 * 1000;
    private static final long CLEANUP_INTERVAL_MILLIS = 60L * 60 * 1000;

    private final TusFileUploadService tus;
    private final UploadService uploadService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public TusUploadController(UploadService uploadService, CurrentSite currentSite, OperateLogService operateLog,
            @Value("${cms.upload.temp-dir}") String tempDir, @Value("${cms.upload.file-max-mb}") long maxMb,
            @Value("${server.servlet.context-path:}") String contextPath) {
        if (maxMb < 1) {
            throw new IllegalArgumentException("cms.upload.file-max-mb 至少是 1，现在是 " + maxMb);
        }
        this.uploadService = uploadService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
        this.tus = new TusFileUploadService()
                .withStoragePath(Path.of(tempDir).toAbsolutePath().normalize().toString())
                .withUploadUri(contextPath + TUS_PATH)
                .withMaxUploadSize(maxMb * 1024 * 1024)
                .withUploadExpirationPeriod(EXPIRE_MILLIS);
    }

    /** tus 协议的全部请求：新建上传、传一段、问传到哪了、取消 */
    @RequestMapping(value = { TUS_PATH, TUS_PATH + "/**" }, method = { RequestMethod.POST, RequestMethod.PATCH,
            RequestMethod.HEAD, RequestMethod.DELETE, RequestMethod.OPTIONS })
    public void tus(HttpServletRequest request, HttpServletResponse response,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser) throws IOException {
        if ("POST".equals(request.getMethod())) {
            // 新建上传时就看格式，不收的格式一个字节都不传
            uploadService.checkFileName(fileNameIn(request.getHeader(METADATA_HEADER)));
        }
        tus.process(request, response, ownerOf(loginUser));
    }

    /**
     * 文件传完以后收下它。upload 是 tus 给这个上传的地址。
     * 成功返回 {"path": 存进数据库用的地址, "url": 浏览器下载用的地址, "name": 上传时的文件名}
     */
    @PostMapping("/admin/upload/tus-finish")
    public Map<String, String> finish(@RequestParam String upload,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, HttpServletRequest request)
            throws IOException {
        String uri = pathOf(upload);
        String owner = ownerOf(loginUser);
        try {
            UploadInfo info = tus.getUploadInfo(uri, owner);
            if (info == null) {
                throw new BusinessException("没有找到这次上传，请重新上传");
            }
            if (info.isUploadInProgress()) {
                throw new BusinessException("文件还没有传完，请重新上传");
            }
            String name = info.getMetadata().get(METADATA_FILE_NAME);
            String path;
            try (InputStream data = tus.getUploadedBytes(uri, owner)) {
                path = uploadService.saveFile(currentSite.getId(), name, data, info.getLength(), loginUser.getId());
            }
            tus.deleteUpload(uri, owner);
            operateLog.record(UploadController.MENU, "上传附件", path);
            return Map.of("path", path, "url", request.getContextPath() + path, "name", name);
        } catch (TusException e) {
            throw new BusinessException("收下上传的文件时出错：" + e.getMessage());
        }
    }

    /** 传了一半就不传了的文件，过期以后从临时文件夹里删掉 */
    @Scheduled(fixedDelay = CLEANUP_INTERVAL_MILLIS, initialDelay = CLEANUP_INTERVAL_MILLIS)
    public void cleanup() {
        try {
            tus.cleanup();
        } catch (IOException e) {
            LOGGER.error("清理没传完的上传文件出错", e);
        }
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> uploadRejected(BusinessException e) {
        return Map.of("message", e.getMessage());
    }

    /** 谁传的只有谁能接着传、能收下 */
    private String ownerOf(LoginUser loginUser) {
        return "user-" + loginUser.getId();
    }

    /** 从浏览器给的上传地址里取出路径部分（去掉 http://域名） */
    private String pathOf(String upload) {
        String path;
        try {
            path = URI.create(upload).getRawPath();
        } catch (IllegalArgumentException e) {
            path = null;
        }
        if (path == null || !path.contains(TUS_PATH + "/")) {
            throw new BusinessException("上传地址不对，请重新上传");
        }
        return path;
    }

    /** 从 Upload-Metadata 头里取出文件名；没有返回 null */
    private String fileNameIn(String metadata) {
        if (metadata == null) {
            return null;
        }
        for (String pair : metadata.split(",")) {
            String[] parts = pair.trim().split("\\s+");
            if (parts.length == 2 && parts[0].equals(METADATA_FILE_NAME)) {
                try {
                    return new String(Base64.getDecoder().decode(parts[1]), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
