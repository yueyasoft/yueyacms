package com.kaifa.cms.content.link;

/** 一条友情链接：别的网站的名称和网址。每个站点的友情链接放在它自己的表里 */
public class Link {

    private Long id;
    private String name;
    private String url;
    /** 排序，数字小的排在前面 */
    private int sort;
    /** 是否在网站上显示 */
    private boolean visible = true;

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

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
