package com.kaifa.cms.content.type;

import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.field.FieldType;

/**
 * 栏目类型里的一个字段：新建栏目时照着它给栏目加一个字段。
 * 内容和栏目的字段（CategoryField）一样，只是不属于哪个栏目。
 */
public class TypeField {

    /** 英文代号，模板里用 content.fields.代号 取值 */
    private String code;
    private String name;
    private FieldType fieldType;
    private boolean required;
    private Integer maxLength;
    private Integer decimalScale;
    /** 下拉选择的选项，一行一个 */
    private String options;
    private String hint;
    private boolean indexed;
    private int sort;

    /** 变成某个栏目的一个新字段（还没保存） */
    public CategoryField toCategoryField(int categoryId) {
        CategoryField field = new CategoryField();
        field.setCategoryId(categoryId);
        field.setCode(code);
        field.setName(name);
        field.setFieldType(fieldType);
        field.setRequired(required);
        field.setMaxLength(maxLength);
        field.setDecimalScale(decimalScale);
        field.setOptions(options);
        field.setHint(hint);
        field.setIndexed(indexed);
        field.setSort(sort);
        return field;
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
