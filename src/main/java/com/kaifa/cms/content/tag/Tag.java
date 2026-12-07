package com.kaifa.cms.content.tag;

/**
 * 标签，对应站点自己的标签表。同一个站点里各栏目的内容共用一套标签。
 */
public class Tag {

    private Long id;
    private String name;
    /** 有多少条内容打了这个标签（草稿也算），只在后台列表里显示用，不存进标签表 */
    private long contentCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getContentCount() {
        return contentCount;
    }

    public void setContentCount(long contentCount) {
        this.contentCount = contentCount;
    }
}
