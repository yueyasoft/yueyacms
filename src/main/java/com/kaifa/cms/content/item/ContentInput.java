package com.kaifa.cms.content.item;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.kaifa.cms.common.BusinessException;

/**
 * 把提交上来的文字整理成保存内容要用的样子。后台的内容表单和发布接口提交的东西格式一样，都用这里。
 */
public final class ContentInput {

    /** 栏目字段的参数名都以它开头，后面接字段的英文代号 */
    public static final String FIELD_PREFIX = "field_";
    /** 发布时间、自定义日期时间字段填回表单时统一用这个格式，和后台的日期选择器（laydate）填出来的一样 */
    public static final DateTimeFormatter INPUT_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ContentInput() {
    }

    /** 发布时间的文字变成时间，写法是 2026-01-31 08:30（中间的空格可以写成 T，后面可以带秒）；没填返回 null，格式不对就报错 */
    public static LocalDateTime parseTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.trim().replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new BusinessException("发布时间的格式不对");
        }
    }

    /** 从提交的全部参数里挑出栏目字段，去掉名字前面的 field_，得到"字段英文代号 → 文字" */
    public static Map<String, String> rawFields(Map<String, String> parameters) {
        Map<String, String> rawFields = new LinkedHashMap<>();
        for (Map.Entry<String, String> parameter : parameters.entrySet()) {
            if (parameter.getKey().startsWith(FIELD_PREFIX)) {
                rawFields.put(parameter.getKey().substring(FIELD_PREFIX.length()), parameter.getValue());
            }
        }
        return rawFields;
    }
}
