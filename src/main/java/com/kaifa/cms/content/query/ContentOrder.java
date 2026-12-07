package com.kaifa.cms.content.query;

/**
 * 模板里调用内容时的排法。
 */
public enum ContentOrder {

    /** 最新发布的在前 */
    LATEST("latest"),
    /** 浏览量多的在前 */
    HOT("hot"),
    /** 随机取，每次调用取到的都不一样 */
    RANDOM("random");

    private final String code;

    ContentOrder(String code) {
        this.code = code;
    }

    /** 模板里写的名字：latest、hot、random */
    public String getCode() {
        return code;
    }

    /** 按模板里写的名字找排法，认不出来返回 null */
    public static ContentOrder ofCode(String code) {
        for (ContentOrder order : values()) {
            if (order.code.equals(code)) {
                return order;
            }
        }
        return null;
    }
}
