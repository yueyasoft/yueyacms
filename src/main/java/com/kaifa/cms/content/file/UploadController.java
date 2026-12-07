package com.kaifa.cms.content.file;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.site.CurrentSite;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 后台上传接口：图片和附件。填写内容时的缩略图、正文插图、图片字段都走这里，所以要求有"内容列表"的权限。
 * 成功返回 {"path": 存进数据库用的地址, "url": 浏览器显示用的地址}，失败返回 {"message": 原因}。
 */
@RestController
@RequireMenu(UploadController.MENU)
public class UploadController {

    /** 上传是填写内容时用的，归在内容列表菜单下 */
    static final String MENU = "content";

    private final UploadService uploadService;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;

    public UploadController(UploadService uploadService, CurrentSite currentSite, OperateLogService operateLog) {
        this.uploadService = uploadService;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    @PostMapping("/admin/upload/image")
    public Map<String, String> uploadImage(@RequestParam(required = false) MultipartFile file,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, HttpServletRequest request) {
        String path = uploadService.saveImage(currentSite.getId(), file, loginUser.getId());
        operateLog.record(MENU, "上传图片", path);
        return Map.of("path", path, "url", request.getContextPath() + path);
    }

    /** 上传附件。成功返回 {"path": 存进数据库用的地址, "url": 浏览器下载用的地址, "name": 上传时的文件名} */
    @PostMapping("/admin/upload/file")
    public Map<String, String> uploadFile(@RequestParam(required = false) MultipartFile file,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, HttpServletRequest request) {
        String path = uploadService.saveFile(currentSite.getId(), file, loginUser.getId());
        operateLog.record(MENU, "上传附件", path);
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        return Map.of("path", path, "url", request.getContextPath() + path, "name", name);
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> uploadRejected(BusinessException e) {
        return Map.of("message", e.getMessage());
    }
}
