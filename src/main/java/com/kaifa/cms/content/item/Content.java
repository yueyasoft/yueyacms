package com.kaifa.cms.content.item;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import com.kaifa.cms.common.TimeText;

/**
 * 一条内容。每个栏目的内容存在栏目自己的数据表里，编号（id）只在本栏目内不重复，
 * 所以要指明一条内容，得同时说是哪个栏目（categoryId）的第几号。
 * 标题、状态、发布时间这些是每个栏目都有的；栏目自己加的字段读出来放在 fields 里。
 */
public class Content {

    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_PUBLISHED = 1;
    public static final int STATUS_OFFLINE = 2;
    /** 待审核：发布的人所在的角色要审核，审核通过以前网站上看不到 */
    public static final int STATUS_PENDING = 3;
    /** 在回收站：删除时先放进这里，网站上看不到，可以恢复；彻底删除才真的删掉 */
    public static final int STATUS_DELETED = 4;

    private Long id;
    /** 所属栏目。大栏目和下级栏目共用一张表，表里记着每条内容属于哪个栏目 */
    private Integer categoryId;
    /** 所属栏目的名称，由程序读出来以后填上 */
    private String categoryName;
    /** 所属栏目的英文代号，前台拼网址用，由程序读出来以后填上 */
    private String categoryCode;
    /** 内容页所在的文件夹：大栏目的英文代号（下级栏目的内容也在大栏目下面） */
    private String contentFolder;
    /** 标题：浏览器标签上、内容页的大标题、列表、上一篇下一篇都用它 */
    private String title;
    /** 副标题，也就是很短的标题，可以不填。程序自带的页面不显示它，模板里想用的地方自己调用 */
    private String subtitle;
    /** 关键词，可以不填 */
    private String keywords;
    /** 描述：给搜索引擎看，列表里的简介也用它，可以不填 */
    private String description;
    /** 来源（转载时注明出处）和来源的网址，可以不填 */
    private String source;
    private String sourceUrl;
    /** 推荐、头条：模板里可以只调用推荐的或头条的 */
    private boolean recommend;
    private boolean headline;
    private LocalDateTime updatedAt;
    /** 缩略图的地址（以 /upload/ 开头），没有缩略图时为空 */
    private String cover;
    private String author;
    /** 栏目自己的字段：字段英文代号 → 值。列表里不取，只有取单条内容时才有 */
    private Map<String, Object> fields = new LinkedHashMap<>();
    private int status = STATUS_DRAFT;
    private boolean top;
    private int sort;
    private LocalDateTime publishAt;
    /** 浏览量。数据库里的数字比实际的最多晚半分钟（见 ViewCounter） */
    private long views;
    private Long createdBy;

    public boolean isPublished() {
        return status == STATUS_PUBLISHED;
    }

    public boolean isPending() {
        return status == STATUS_PENDING;
    }

    public boolean isDeleted() {
        return status == STATUS_DELETED;
    }

    /** 状态的中文说法 */
    public String getStatusText() {
        return switch (status) {
            case STATUS_PUBLISHED -> "已发布";
            case STATUS_OFFLINE -> "已下线";
            case STATUS_PENDING -> "待审核";
            case STATUS_DELETED -> "在回收站";
            default -> "草稿";
        };
    }

    /** 发布时间的文字形式，没发布过返回空字符串 */
    public String getPublishAtText() {
        return TimeText.format(publishAt);
    }

    /** 发布时间写成表单里日期时间输入框要的样子，没有返回空字符串 */
    public String getPublishAtInput() {
        return publishAt == null ? "" : publishAt.format(ContentInput.INPUT_TIME_FORMAT);
    }

    /** 修改时间的文字形式 */
    public String getUpdatedAtText() {
        return TimeText.format(updatedAt);
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isRecommend() {
        return recommend;
    }

    public void setRecommend(boolean recommend) {
        this.recommend = recommend;
    }

    public boolean isHeadline() {
        return headline;
    }

    public void setHeadline(boolean headline) {
        this.headline = headline;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getContentFolder() {
        return contentFolder;
    }

    /** 所属栏目在网址里的路径：大栏目是 xinwen，下级栏目是 xinwen/guonei。模板里链到所属栏目用 urls.category(item.categoryPath) */
    public String getCategoryPath() {
        if (contentFolder == null || contentFolder.equals(categoryCode)) {
            return categoryCode;
        }
        return contentFolder + "/" + categoryCode;
    }

    public void setContentFolder(String contentFolder) {
        this.contentFolder = contentFolder;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Map<String, Object> getFields() {
        return fields;
    }

    public void setFields(Map<String, Object> fields) {
        this.fields = fields;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public boolean isTop() {
        return top;
    }

    public void setTop(boolean top) {
        this.top = top;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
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

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }
}
