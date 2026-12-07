package com.kaifa.cms.content.item;

import java.time.LocalDateTime;

/**
 * 指明一条内容：哪个栏目的第几号。跨栏目找内容时先查出它，再去栏目的数据表里取内容。
 * 发布时间和浏览量只有模板调用内容的查询会带出来，用来把几个栏目各自的前几条合起来再排一次。
 */
public class ContentRef {

    private int categoryId;
    private long contentId;
    private LocalDateTime publishAt;
    private long views;

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public long getContentId() {
        return contentId;
    }

    public void setContentId(long contentId) {
        this.contentId = contentId;
    }

    public LocalDateTime getPublishAt() {
        return publishAt;
    }

    public void setPublishAt(LocalDateTime publishAt) {
        this.publishAt = publishAt;
    }

    public long getViews() {
        return views;
    }

    public void setViews(long views) {
        this.views = views;
    }
}
