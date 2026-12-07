package com.kaifa.cms.common;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 字符串处理的小工具，从各处提取出来的。
 */
public final class StringUtils {

    private StringUtils() {
    }

    /** 太长的截到 max 个字，空的变成 null */
    public static String cut(String text, int max) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    /**
     * 数据库 LIKE 搜索用：把用户填的关键字里的特殊字符转义，然后前后加上百分号。
     * 用户填的 \ % _ 在 LIKE 里有特殊含义，这里在前面加反斜杠让它们当普通字符。
     * 空的返回 null
     */
    public static String likePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String trimmed = keyword.trim();
        String backslash = "\\";
        String escaped = trimmed.replace(backslash, backslash + backslash)
                .replace("%", backslash + "%")
                .replace("_", backslash + "_");
        return "%" + escaped + "%";
    }

    /** 取当前请求，没在请求里就返回 null（比如定时任务、启动时） */
    public static HttpServletRequest currentRequest() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest()
                : null;
    }

    /** 悄悄删掉一个文件，删不掉或本来就没有都不报错。处理临时文件用 */
    public static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (Exception ignored) {
        }
    }
}
