package com.kaifa.cms.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.kaifa.cms.common.BusinessException;

/**
 * 发布接口出错时回给对方的内容：{"ok": false, "message": 原因}。
 * 密钥的问题回 401，提交的东西有问题（栏目不存在、必填项没填……）回 400。
 */
@RestControllerAdvice(basePackageClasses = ApiExceptionHandler.class)
public class ApiExceptionHandler {

    @ExceptionHandler(ApiKeyException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, Object> keyRejected(ApiKeyException e) {
        return failure(e.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> rejected(BusinessException e) {
        return failure(e.getMessage());
    }

    /** 该写 true/false 或数字的地方写了别的 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> wrongType(MethodArgumentTypeMismatchException e) {
        return failure(e.getName() + " 的写法不对，可以用 /api/fields 查每一项该怎么写");
    }

    /** 提交的文字不是 UTF-8 编码的（有的采集器默认用 GBK），服务器读不出来 */
    @ExceptionHandler(InvalidParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> wrongEncoding(InvalidParameterException e) {
        return failure("提交的内容读不出来：文字要用 UTF-8 编码提交，请把采集器的发布编码改成 UTF-8");
    }

    private Map<String, Object> failure(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", false);
        result.put("message", message);
        return result;
    }
}
