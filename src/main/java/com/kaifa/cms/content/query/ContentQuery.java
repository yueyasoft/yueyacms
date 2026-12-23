package com.kaifa.cms.content.query;

import java.util.List;

import com.kaifa.cms.content.category.Category;

/**
 * 模板里一次"调用内容"的全部条件。
 */
public class ContentQuery {

    /** 从哪些栏目里取。不能是空的 */
    private List<Category> categories;
    private ContentOrder order = ContentOrder.LATEST;
    /** 取多少条 */
    private int count;
    /** 只要有缩略图的 */
    private boolean coverOnly;
    /** 只要推荐的 */
    private boolean recommendOnly;
    /** 只要头条的 */
    private boolean headlineOnly;
    /** 只要置顶的 */
    private boolean topOnly;
    /** 只要打了这些标签中任意一个的；null 表示不按标签找，空的表示"要按标签找但一个标签都没有"（结果就是空的） */
    private List<Long> tagIds;
    /**
     * 只要标签或关键词里有这些词中任意一个的（专题页用）；null 表示不按词找，空的表示"要按词找但一个词都没有"（结果就是空的）。
     * 关键词要拆开以后整个词相同才算
     */
    private List<String> words;
    /** words 里那些正好是站点标签名称的词，对应的标签编号；按词找时才有 */
    private List<Long> wordTagIds = List.of();
    /** 要排除的那一条内容所在的栏目编号（一般是正在显示的这条内容自己）；不排除时为 null */
    private Integer excludeCategoryId;
    private Long excludeContentId;

    public List<Category> getCategories() {
        return categories;
    }

    public void setCategories(List<Category> categories) {
        this.categories = categories;
    }

    public ContentOrder getOrder() {
        return order;
    }

    public void setOrder(ContentOrder order) {
        this.order = order;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public boolean isCoverOnly() {
        return coverOnly;
    }

    public void setCoverOnly(boolean coverOnly) {
        this.coverOnly = coverOnly;
    }

    public boolean isRecommendOnly() {
        return recommendOnly;
    }

    public void setRecommendOnly(boolean recommendOnly) {
        this.recommendOnly = recommendOnly;
    }

    public boolean isHeadlineOnly() {
        return headlineOnly;
    }

    public void setHeadlineOnly(boolean headlineOnly) {
        this.headlineOnly = headlineOnly;
    }

    public boolean isTopOnly() {
        return topOnly;
    }

    public void setTopOnly(boolean topOnly) {
        this.topOnly = topOnly;
    }

    public List<Long> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<Long> tagIds) {
        this.tagIds = tagIds;
    }

    public List<String> getWords() {
        return words;
    }

    public void setWords(List<String> words) {
        this.words = words;
    }

    public List<Long> getWordTagIds() {
        return wordTagIds;
    }

    public void setWordTagIds(List<Long> wordTagIds) {
        this.wordTagIds = wordTagIds;
    }

    public Integer getExcludeCategoryId() {
        return excludeCategoryId;
    }

    public Long getExcludeContentId() {
        return excludeContentId;
    }

    /** 条件一样、不排除任何一条、取 count 条的一份（整批生成时共用结果用，见 ContentQueryService.list） */
    public ContentQuery sharedCopy(int count) {
        ContentQuery copy = new ContentQuery();
        copy.categories = categories;
        copy.order = order;
        copy.count = count;
        copy.coverOnly = coverOnly;
        copy.recommendOnly = recommendOnly;
        copy.headlineOnly = headlineOnly;
        copy.topOnly = topOnly;
        copy.tagIds = tagIds;
        copy.words = words;
        copy.wordTagIds = wordTagIds;
        return copy;
    }

    /** 排除某个栏目的某一条内容 */
    public void exclude(int categoryId, long contentId) {
        this.excludeCategoryId = categoryId;
        this.excludeContentId = contentId;
    }

    /** 这个栏目里要排除的内容编号；这个栏目里没有要排除的返回 null */
    public Long excludeIdIn(int categoryId) {
        return excludeCategoryId != null && excludeCategoryId == categoryId ? excludeContentId : null;
    }
}
