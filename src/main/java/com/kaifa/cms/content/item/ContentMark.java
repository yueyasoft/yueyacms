package com.kaifa.cms.content.item;

/**
 * 内容上能打的三种记号：置顶、推荐、头条。
 * 后台列表按记号筛选、给内容打上或去掉记号，都用这里的定义。
 */
public enum ContentMark {

    TOP("top", "is_top", "置顶"),
    RECOMMEND("recommend", "is_recommend", "推荐"),
    HEADLINE("headline", "is_headline", "头条");

    /** 网址和表单里用的代号 */
    private final String code;
    /** 数据表里对应的字段 */
    private final String column;
    /** 页面上显示的名字 */
    private final String label;

    ContentMark(String code, String column, String label) {
        this.code = code;
        this.column = column;
        this.label = label;
    }

    /** 按代号找记号，没有这个代号返回 null */
    public static ContentMark of(String code) {
        for (ContentMark mark : values()) {
            if (mark.code.equals(code)) {
                return mark;
            }
        }
        return null;
    }

    public String getCode() {
        return code;
    }

    public String getColumn() {
        return column;
    }

    public String getLabel() {
        return label;
    }
}
