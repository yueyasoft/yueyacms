package com.kaifa.cms.content.field;

import java.util.List;

/**
 * 栏目的一个字段，对应数据表 cms_category_field。
 */
public class CategoryField {

    private Integer id;
    private Integer categoryId;
    /** 英文代号，也是栏目数据表里的字段名 */
    private String code;
    private String name;
    private FieldType fieldType;
    private boolean required;
    /** 单行文字最多多少个字，其他类型为空 */
    private Integer maxLength;
    /** 小数保留几位，其他类型为空 */
    private Integer decimalScale;
    /** 下拉选择的选项，一行一个，其他类型为空 */
    private String options;
    /** 显示在输入框下面的填写说明 */
    private String hint;
    /** 是否建了索引 */
    private boolean indexed;
    private int sort;

    /** 下拉选择的选项，拆成一个一个的 */
    public List<String> getOptionList() {
        if (options == null || options.isBlank()) {
            return List.of();
        }
        return options.lines().map(String::trim).filter(line -> !line.isEmpty()).distinct().toList();
    }

    /** 小数输入框每次增减多少：保留 2 位就是 0.01，保留 0 位就是 1 */
    public String getInputStep() {
        int scale = decimalScale == null ? 0 : decimalScale;
        return scale == 0 ? "1" : "0." + "0".repeat(scale - 1) + "1";
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FieldType getFieldType() {
        return fieldType;
    }

    public void setFieldType(FieldType fieldType) {
        this.fieldType = fieldType;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public Integer getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(Integer maxLength) {
        this.maxLength = maxLength;
    }

    public Integer getDecimalScale() {
        return decimalScale;
    }

    public void setDecimalScale(Integer decimalScale) {
        this.decimalScale = decimalScale;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint;
    }

    public boolean isIndexed() {
        return indexed;
    }

    public void setIndexed(boolean indexed) {
        this.indexed = indexed;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }
}
