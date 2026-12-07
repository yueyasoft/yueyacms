package com.kaifa.cms.common;

/**
 * 整理和检查用户在表单里填的文字。
 */
public final class TextInput {

    private TextInput() {
    }

    /** 去掉前后空格；什么都没填就返回 null，数据库里存成空 */
    public static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * 检查一个网址：必须以 http:// 或 https:// 开头，中间不能有空格，不能超过最大长度。
     * label 是这一项在页面上的名字。返回检查过的网址。
     */
    public static String checkUrl(String label, String url, int maxLength) {
        boolean wellFormed = (url.startsWith("http://") || url.startsWith("https://"))
                && url.chars().noneMatch(Character::isWhitespace);
        if (!wellFormed) {
            throw new BusinessException(label + "要填完整的网址，以 http:// 或 https:// 开头");
        }
        checkLength(label, url, maxLength);
        return url;
    }

    /** 超过最大字数就报错，label 是这一项在页面上的名字。没填的不检查 */
    public static void checkLength(String label, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw new BusinessException(label + "不能超过 " + maxLength + " 个字");
        }
    }
}
