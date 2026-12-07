package com.kaifa.cms.content.type;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个栏目类型：代号、叫什么、有哪些字段。
 * 新建栏目时选了某个类型，就照着它给栏目加字段。
 */
public class CategoryTypeDefinition {

    /** 代号，记在栏目上，表示这个栏目是什么类型 */
    private String code;
    private String name;
    private List<TypeField> fields = new ArrayList<>();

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

    public List<TypeField> getFields() {
        return fields;
    }

    public void setFields(List<TypeField> fields) {
        this.fields = fields;
    }
}
