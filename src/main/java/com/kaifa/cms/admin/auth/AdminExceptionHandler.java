package com.kaifa.cms.admin.auth;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 后台统一处理几种通用的出错情况：没有权限、上传的文件过大。
 */
@ControllerAdvice
public class AdminExceptionHandler {

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() {
        return "admin/forbidden";
    }

    /** 上传的文件大到连服务器都不肯收时，给上传的页面一个能看懂的原因 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    @ResponseBody
    public Map<String, String> uploadTooLarge() {
        return Map.of("message", "文件太大，无法上传");
    }
}
