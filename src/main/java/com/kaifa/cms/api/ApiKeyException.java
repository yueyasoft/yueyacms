package com.kaifa.cms.api;

/**
 * 发布接口的密钥不对，或者这个站点没开发布接口。
 */
public class ApiKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ApiKeyException(String message) {
        super(message);
    }
}
