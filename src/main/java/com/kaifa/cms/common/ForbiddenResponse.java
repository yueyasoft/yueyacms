package com.kaifa.cms.common;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 在请求还没进到程序里面时（过滤器里）直接拒绝：回一句中文说明，不给页面。
 */
public final class ForbiddenResponse {

    private ForbiddenResponse() {
    }

    public static void send(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType("text/plain;charset=UTF-8");
        response.getOutputStream().write(message.getBytes(StandardCharsets.UTF_8));
    }
}
