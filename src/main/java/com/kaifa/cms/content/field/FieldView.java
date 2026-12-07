package com.kaifa.cms.content.field;

import java.util.List;

/**
 * 一个栏目字段连同它的值，整理成页面上好直接显示的样子。前台通用的详情模板用它逐个字段显示。
 */
public class FieldView {

    private final CategoryField field;
    private final String text;
    private final List<String> images;

    public FieldView(CategoryField field, String text, List<String> images) {
        this.field = field;
        this.text = text;
        this.images = images;
    }

    public CategoryField getField() {
        return field;
    }

    /** 值的文字形式；图片类型的字段这里是空字符串，图片在 images 里 */
    public String getText() {
        return text;
    }

    /** 图片地址（以 /upload/ 开头），只有单张图片、多张图片类型的字段才有 */
    public List<String> getImages() {
        return images;
    }

    /** 这个字段有没有填东西 */
    public boolean isFilled() {
        return !text.isEmpty() || !images.isEmpty();
    }
}
