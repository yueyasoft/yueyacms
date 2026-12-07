package com.kaifa.cms.system.site;

import java.util.regex.Pattern;

/**
 * 站点的前缀：这个站点的数据表名以它开头，模板文件夹、静态文件夹用它当名字。前缀的规则只写在这一个文件里。
 * 前缀就是站点的域名。域名还没填的站点（只有第一次进后台之前的默认站点会这样）先用"site-站点编号"顶着，
 * 填了域名以后程序会把它的表和文件夹改成域名。
 */
public final class SitePrefix {

    private static final String PLACEHOLDER_START = "site-";
    private static final Pattern PLACEHOLDER = Pattern.compile(PLACEHOLDER_START + "\\d+");

    private SitePrefix() {
    }

    /** 站点的前缀：有域名用域名，没有就用临时的"site-站点编号" */
    public static String of(int siteId, String domain) {
        return domain == null ? PLACEHOLDER_START + siteId : domain;
    }

    /** 这个域名是不是长得和临时前缀一样（site-数字）。这样的域名不让用，免得和临时前缀混在一起 */
    public static boolean looksLikePlaceholder(String domain) {
        return PLACEHOLDER.matcher(domain).matches();
    }

    /** 前缀用在数据表名里的样子：数据库的表名不能有点和短横线，都换成下划线 */
    public static String forTableName(String text) {
        return text.replace('.', '_').replace('-', '_');
    }
}
