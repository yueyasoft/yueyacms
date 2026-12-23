package com.kaifa.cms.content.category;

import java.util.ArrayList;
import java.util.List;

/**
 * 栏目，对应数据表 cms_category。
 * 一个栏目就是一种内容：有自己的字段、自己的数据表（tableName），用一个列表模板和一个内容模板。
 * 栏目最多两级：大栏目下面可以有下级栏目。下级栏目不另建表，和上级栏目共用一张表、一套字段，
 * 表里每条内容记着自己属于哪个栏目。网址：大栏目 /大栏目/，下级栏目 /大栏目/下级栏目/，
 * 内容页不管属于哪一级都是 /大栏目/编号.html（共用一张表，编号不会重复）。
 * 数据表的名字由程序按"站点域名 + 大栏目英文代号"算出来；模板可以选，几个栏目可以共用一个（见 CategoryTemplates）。
 */
public class Category {

    public static final int DEFAULT_PAGE_SIZE = 10;

    private Integer id;
    private int siteId;
    /** 上级栏目的编号，0 表示没有上级（它自己就是大栏目）。建好后不能换 */
    private int parentId;
    /** 上级栏目的英文代号，从数据库读栏目时一起带出来，没有上级是 null */
    private String parentCode;
    /** 前台用：上级栏目（没有是 null）和下级栏目，由 CategoryService.navList、frontFlat 填上 */
    private Category parent;
    private List<Category> children = new ArrayList<>();
    private String name;
    private String code;
    /** 栏目类型的代号（见 BuiltInCategoryTypes），新建栏目时选定，以后不能换 */
    private String typeCode;
    /** 存放这个栏目内容的数据表，新建栏目时由程序建好 */
    private String tableName;
    /** 栏目页的网页标题，可以不填 */
    private String title;
    /** 给搜索引擎看的关键词，可以不填 */
    private String keywords;
    /** 给搜索引擎看的栏目简介，可以不填 */
    private String description;
    private int sort;
    /** 导航里显不显示这个栏目。只管导航，栏目页、内容页照样生成 */
    private boolean visible = true;
    /** 栏目页每页显示几条内容 */
    private int pageSize = DEFAULT_PAGE_SIZE;
    /**
     * 列表模板（单页栏目是单页模板）和内容模板的文件名，不带站点文件夹，例如 list_news.ftlh。单页栏目没有内容模板。
     * 保存栏目时这里放的是表单里选的：null 表示不改（新建时就是单独建一套），空字符串表示单独建一套
     */
    private String listTemplate;
    private String detailTemplate;
    /** 专题栏目调用哪个栏目的内容（栏目编号），别的类型的栏目是 0。选的是大栏目时连它的下级栏目一起调用 */
    private int sourceCategoryId;
    /**
     * 调用栏目的英文代号。从数据库读栏目时一起带出来，没有是 null。
     * 导入栏目包、整站包时包里只有代号：保存栏目时 sourceCategoryId 是 0 而这里有值，就按代号去找
     */
    private String sourceCode;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public int getSiteId() {
        return siteId;
    }

    public void setSiteId(int siteId) {
        this.siteId = siteId;
    }

    public int getParentId() {
        return parentId;
    }

    public void setParentId(int parentId) {
        this.parentId = parentId;
    }

    public String getParentCode() {
        return parentCode;
    }

    public void setParentCode(String parentCode) {
        this.parentCode = parentCode;
    }

    public Category getParent() {
        return parent;
    }

    public void setParent(Category parent) {
        this.parent = parent;
    }

    public List<Category> getChildren() {
        return children;
    }

    public void setChildren(List<Category> children) {
        this.children = children;
    }

    /** 是不是下级栏目 */
    public boolean isChild() {
        return parentId > 0;
    }

    /** 网址里的栏目路径：大栏目是 xinwen，下级栏目是 xinwen/guonei */
    public String getPath() {
        return isChild() ? parentCode + "/" + code : code;
    }

    /** 内容页所在的文件夹：大栏目的英文代号（下级栏目的内容也放在大栏目下） */
    public String getContentFolder() {
        return isChild() ? parentCode : code;
    }

    /** 栏目字段记在哪个栏目名下：下级栏目和上级用同一张表、同一套字段，记在上级名下 */
    public int fieldOwnerId() {
        return isChild() ? parentId : id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public String getListTemplate() {
        return listTemplate;
    }

    public void setListTemplate(String listTemplate) {
        this.listTemplate = listTemplate;
    }

    public String getDetailTemplate() {
        return detailTemplate;
    }

    public void setDetailTemplate(String detailTemplate) {
        this.detailTemplate = detailTemplate;
    }

    public int getSourceCategoryId() {
        return sourceCategoryId;
    }

    public void setSourceCategoryId(int sourceCategoryId) {
        this.sourceCategoryId = sourceCategoryId;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }
}
