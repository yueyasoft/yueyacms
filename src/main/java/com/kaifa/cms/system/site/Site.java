package com.kaifa.cms.system.site;

/**
 * 站点，对应数据表 sys_site。一个站点只有一个域名，建站点时填好，之后不能改。
 */
public class Site {

    private Integer id;
    private String name;
    /** 域名，小写，不带 http 和端口。只有第一次进后台之前的默认站点会是空的 */
    private String domain;
    /** 首页标题，可以不填 */
    private String title;
    private String keywords;
    private String description;
    /** 停用的站点前台打不开 */
    private boolean enabled = true;
    /** 是不是默认站点：没被别的站点填过的域名和 IP 都打开它 */
    private boolean defaultSite;
    /** 发布接口的密钥；空着表示这个站点没开发布接口 */
    private String apiKey;
    /** 有多少个栏目，只在列表里显示用，不存进站点表 */
    private int categoryCount;

    /** 这个站点的数据表名开头的那一段，也是它的模板文件夹、静态文件夹的名字，见 SitePrefix */
    public String getPrefix() {
        return SitePrefix.of(id, domain);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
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

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isDefaultSite() {
        return defaultSite;
    }

    public void setDefaultSite(boolean defaultSite) {
        this.defaultSite = defaultSite;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public int getCategoryCount() {
        return categoryCount;
    }

    public void setCategoryCount(int categoryCount) {
        this.categoryCount = categoryCount;
    }
}
