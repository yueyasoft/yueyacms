package com.kaifa.cms.content.field;

import java.util.List;

import com.kaifa.cms.system.site.SitePrefix;

/**
 * 每个站点自己的几张表：标签表、标签关系表（哪条内容打了哪个标签）、附件表（上传的图片和附件的登记）、
 * 图片使用表（哪条内容用了哪张上传的图片）、友情链接表，还有访问统计的三张：
 * 访问日志表（服务器收到的每次页面请求）、访客记录表（页面上的统计脚本报回来的每次真实访问）、每日汇总表。
 * 这几张表记的都是站点自己的信息，所以一个站点一张，两个站点的数据不放在同一张表里。
 * 这里只管它们叫什么、建表语句怎么写，不连数据库，由 TableSchema 拿去执行。
 * <p>
 * 表名是"站点前缀（域名）+ 两个下划线 + 固定的名字"，点和短横线换成下划线，
 * 例如域名 www.example.com 的表是 www_example_com__tag、www_example_com__content_tag、www_example_com__file……
 * 栏目数据表是"域名_栏目英文代号"，英文代号不会以下划线开头，所以同一个站点里不会和栏目的表重名。
 */
public final class SiteTableSql {

    private static final String TAG_SUFFIX = "__tag";
    private static final String TAG_RELATION_SUFFIX = "__content_tag";
    private static final String FILE_SUFFIX = "__file";
    private static final String FILE_USAGE_SUFFIX = "__file_usage";
    private static final String LINK_SUFFIX = "__link";
    private static final String ACCESS_LOG_SUFFIX = "__access_log";
    private static final String VISIT_SUFFIX = "__visit";
    private static final String STAT_DAILY_SUFFIX = "__stat_daily";
    /** 访问日志表上"哪家蜘蛛 + 时间"的索引，只看某一家蜘蛛的日志时用 */
    public static final String ACCESS_SPIDER_INDEX = "idx_spider";
    /** 访客记录表上"时间、访客、IP、是不是第一次来"的索引，算某一天的总数、各钟点的数时只读它 */
    public static final String VISIT_DAY_INDEX = "idx_day";
    /** 访客记录表上以前只有时间的索引，有了上面那个就不要了 */
    public static final String VISIT_TIME_INDEX = "idx_time";
    private static final String VISIT_DAY_INDEX_COLUMNS = "(`created_at`, `visitor_id`, `ip`, `new_visitor`)";
    /** 每日汇总表上"给人看的另一个说法"那一列 */
    public static final String STAT_LABEL_COLUMN = "label";
    private static final String STAT_LABEL_DEFINITION =
            "VARCHAR(200) DEFAULT NULL COMMENT '给人看的另一个说法（受访页面的标题）'";
    /** 访客记录表上"浏览器的身份标识"那一列 */
    public static final String VISIT_USER_AGENT_COLUMN = "user_agent";

    private SiteTableSql() {
    }

    /** 这个站点的标签表 */
    public static String tagTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + TAG_SUFFIX;
    }

    /** 这个站点的标签关系表叫什么 */
    public static String tagRelationTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + TAG_RELATION_SUFFIX;
    }

    /** 这个站点的附件表（上传的图片和附件的登记） */
    public static String fileTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + FILE_SUFFIX;
    }

    /** 这个站点的图片使用表叫什么 */
    public static String fileUsageTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + FILE_USAGE_SUFFIX;
    }

    /** 这个站点的友情链接表叫什么 */
    public static String linkTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + LINK_SUFFIX;
    }

    /** 这个站点的访问日志表叫什么 */
    public static String accessLogTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + ACCESS_LOG_SUFFIX;
    }

    /** 这个站点的访客记录表叫什么 */
    public static String visitTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + VISIT_SUFFIX;
    }

    /** 这个站点的每日统计汇总表叫什么 */
    public static String statDailyTable(String sitePrefix) {
        return SitePrefix.forTableName(sitePrefix) + STAT_DAILY_SUFFIX;
    }

    /** 这个站点自己的全部表（不含栏目的数据表）叫什么 */
    public static List<String> tables(String sitePrefix) {
        return List.of(tagTable(sitePrefix), tagRelationTable(sitePrefix), fileTable(sitePrefix),
                fileUsageTable(sitePrefix), linkTable(sitePrefix), accessLogTable(sitePrefix),
                visitTable(sitePrefix), statDailyTable(sitePrefix));
    }

    /** 建这个站点自己的全部表用的语句，已经有的表不动 */
    public static List<String> createTables(String sitePrefix) {
        return List.of(createTag(tagTable(sitePrefix)), createTagRelation(tagRelationTable(sitePrefix)),
                createFile(fileTable(sitePrefix)), createFileUsage(fileUsageTable(sitePrefix)),
                createLink(linkTable(sitePrefix)), createAccessLog(accessLogTable(sitePrefix)),
                createVisit(visitTable(sitePrefix)), createStatDaily(statDailyTable(sitePrefix)));
    }

    /**
     * 访问日志表：服务器收到的每次页面请求一行，不管是人、搜索引擎的蜘蛛还是采集程序。
     * kind 是程序看身份标识认出来的：spider 搜索引擎的蜘蛛（spider 列是哪家），bot 自己说明是程序的，
     * other 看着像浏览器（页面上的统计脚本报回来了才算真人，见访客记录表）。只留一段时间，定时清理
     */
    private static String createAccessLog(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`created_at` DATETIME NOT NULL COMMENT '访问时间',"
                + "`ip` VARCHAR(45) NOT NULL COMMENT '来访的 IP',"
                + "`region` VARCHAR(100) DEFAULT NULL COMMENT 'IP 所在地区：国家 省 市',"
                + "`isp` VARCHAR(50) DEFAULT NULL COMMENT 'IP 的运营商',"
                + "`method` VARCHAR(10) NOT NULL COMMENT '请求方式：GET、POST……',"
                + "`url` VARCHAR(500) NOT NULL COMMENT '访问的网址（不带域名）',"
                + "`status` SMALLINT NOT NULL COMMENT '返回的状态码：200 正常，404 找不到……',"
                + "`kind` VARCHAR(10) NOT NULL COMMENT 'spider 蜘蛛，bot 自己说明是程序的，other 像浏览器',"
                + "`spider` VARCHAR(20) DEFAULT NULL COMMENT '是哪家的蜘蛛',"
                + "`user_agent` VARCHAR(500) DEFAULT NULL COMMENT '浏览器或程序的身份标识',"
                + "`referer` VARCHAR(500) DEFAULT NULL COMMENT '从哪个网址点过来的',"
                + " PRIMARY KEY (`id`),"
                + " KEY `idx_time` (`created_at`),"
                + " KEY `idx_kind` (`kind`, `created_at`),"
                + " KEY `" + ACCESS_SPIDER_INDEX + "` (`spider`, `created_at`),"
                + " KEY `idx_ip` (`ip`, `created_at`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='访问日志'";
    }

    /** 给已有的访问日志表补上"哪家蜘蛛 + 时间"的索引 */
    public static String addAccessSpiderIndex(String table) {
        return "ALTER TABLE `" + TableSql.table(table) + "` ADD INDEX `" + ACCESS_SPIDER_INDEX
                + "` (`spider`, `created_at`)";
    }

    /**
     * 访客记录表：页面打开以后，页面上的统计脚本报回来一次就是一行。能跑脚本的是真人（蜘蛛报回来的不记）。
     * visitor_id 是浏览器里存的一个随机号，用来算有几个人。只留一段时间，定时清理
     */
    private static String createVisit(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`created_at` DATETIME NOT NULL COMMENT '访问时间',"
                + "`visitor_id` CHAR(32) NOT NULL COMMENT '访客编号（浏览器里存的随机号）',"
                + "`new_visitor` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是不是第一次来',"
                + "`ip` VARCHAR(45) NOT NULL COMMENT '来访的 IP',"
                + "`country` VARCHAR(30) DEFAULT NULL COMMENT '国家',"
                + "`province` VARCHAR(30) DEFAULT NULL COMMENT '省',"
                + "`city` VARCHAR(30) DEFAULT NULL COMMENT '市',"
                + "`isp` VARCHAR(50) DEFAULT NULL COMMENT '运营商',"
                + "`url` VARCHAR(500) NOT NULL COMMENT '看的页面（不带域名）',"
                + "`title` VARCHAR(200) DEFAULT NULL COMMENT '页面标题',"
                + "`referer` VARCHAR(500) DEFAULT NULL COMMENT '从哪个网址点过来的',"
                + "`source` VARCHAR(10) NOT NULL COMMENT 'direct 直接打开，search 搜索引擎，external 别的网站，internal 站内',"
                + "`source_name` VARCHAR(100) DEFAULT NULL COMMENT '哪个搜索引擎，或者哪个网站',"
                + "`device` VARCHAR(10) DEFAULT NULL COMMENT '电脑、手机、平板',"
                + "`browser` VARCHAR(30) DEFAULT NULL COMMENT '浏览器',"
                + "`os` VARCHAR(30) DEFAULT NULL COMMENT '操作系统',"
                + "`screen` VARCHAR(20) DEFAULT NULL COMMENT '屏幕大小',"
                + "`" + VISIT_USER_AGENT_COLUMN + "` VARCHAR(500) DEFAULT NULL COMMENT '浏览器的身份标识',"
                + " PRIMARY KEY (`id`),"
                + " KEY `" + VISIT_DAY_INDEX + "` " + VISIT_DAY_INDEX_COLUMNS + ","
                + " KEY `idx_ip` (`ip`, `created_at`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='访客记录'";
    }

    /** 给已有的访客记录表补上"时间、访客、IP、是不是第一次来"的索引 */
    public static String addVisitDayIndex(String table) {
        return "ALTER TABLE `" + TableSql.table(table) + "` ADD INDEX `" + VISIT_DAY_INDEX + "` "
                + VISIT_DAY_INDEX_COLUMNS;
    }

    /** 去掉已有的访客记录表上只有时间的那个索引 */
    public static String dropVisitTimeIndex(String table) {
        return "ALTER TABLE `" + TableSql.table(table) + "` DROP INDEX `" + VISIT_TIME_INDEX + "`";
    }

    /** 给已有的每日汇总表补上"给人看的另一个说法"那一列 */
    public static String addStatLabel(String table) {
        return "ALTER TABLE `" + TableSql.table(table) + "` ADD COLUMN `" + STAT_LABEL_COLUMN + "` "
                + STAT_LABEL_DEFINITION + " AFTER `name`";
    }

    /** 给已有的访客记录表补上"浏览器的身份标识"那一列 */
    public static String addVisitUserAgent(String table) {
        return "ALTER TABLE `" + TableSql.table(table) + "` ADD COLUMN `" + VISIT_USER_AGENT_COLUMN
                + "` VARCHAR(500) DEFAULT NULL COMMENT '浏览器的身份标识'";
    }

    /**
     * 每日汇总表：每天把前一天的访问日志、访客记录算成这里的几十行，永久保留。
     * item 是哪一项（total 总数、spider 蜘蛛、source 来源……），name 是这一项里的哪一个（百度、广东省……），
     * label 是给人看的另一个说法（受访页面的标题，别的项没有），pv 次数，uv 访客数，ip IP 数
     */
    private static String createStatDaily(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`stat_date` DATE NOT NULL COMMENT '哪一天',"
                + "`item` VARCHAR(20) NOT NULL COMMENT '哪一项',"
                + "`name` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '这一项里的哪一个',"
                + "`" + STAT_LABEL_COLUMN + "` " + STAT_LABEL_DEFINITION + ","
                + "`pv` BIGINT NOT NULL DEFAULT 0 COMMENT '次数',"
                + "`uv` BIGINT NOT NULL DEFAULT 0 COMMENT '访客数',"
                + "`ip` BIGINT NOT NULL DEFAULT 0 COMMENT 'IP 数',"
                + " PRIMARY KEY (`stat_date`, `item`, `name`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日访问统计'";
    }

    /** 标签表：一行是一个标签。同一个站点里各栏目的内容共用这一套标签 */
    private static String createTag(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '标签编号',"
                + "`name` VARCHAR(30) NOT NULL COMMENT '标签名称',"
                + "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',"
                + " PRIMARY KEY (`id`),"
                + " UNIQUE KEY `uk_name` (`name`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签'";
    }

    /** 标签关系表：一行就是"这个标签打在了这条内容上"。一条内容用"栏目编号 + 内容编号"指明 */
    private static String createTagRelation(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`tag_id` BIGINT NOT NULL COMMENT '标签编号',"
                + "`category_id` INT NOT NULL COMMENT '内容所属栏目',"
                + "`content_id` BIGINT NOT NULL COMMENT '内容在栏目数据表里的编号',"
                + " PRIMARY KEY (`tag_id`, `category_id`, `content_id`),"
                + " KEY `idx_content` (`category_id`, `content_id`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容的标签'";
    }

    /** 附件表：一行是一个上传的图片或附件 */
    private static String createFile(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '附件编号',"
                + "`original_name` VARCHAR(200) NOT NULL COMMENT '上传时的文件名',"
                + "`path` VARCHAR(300) NOT NULL COMMENT '保存位置',"
                + "`file_type` VARCHAR(20) NOT NULL COMMENT '类型：image 图片，file 其他文件',"
                + "`file_size` BIGINT NOT NULL DEFAULT 0 COMMENT '大小，单位字节',"
                + "`uploaded_by` BIGINT DEFAULT NULL COMMENT '上传人',"
                + "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',"
                + " PRIMARY KEY (`id`),"
                + " KEY `idx_type` (`file_type`, `created_at`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件'";
    }

    /** 图片使用表：一行就是"这条内容用了这张上传的图片"。附件管理靠它判断一张图能不能删 */
    private static String createFileUsage(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`category_id` INT NOT NULL COMMENT '内容所属栏目',"
                + "`content_id` BIGINT NOT NULL COMMENT '内容在栏目数据表里的编号',"
                + "`path` VARCHAR(300) NOT NULL COMMENT '图片的保存位置，和附件表的 path 一致',"
                + " PRIMARY KEY (`category_id`, `content_id`, `path`),"
                + " KEY `idx_path` (`path`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容用到的图片'";
    }

    /** 友情链接表：一行是一条友情链接 */
    private static String createLink(String table) {
        return "CREATE TABLE IF NOT EXISTS `" + TableSql.table(table) + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`name` VARCHAR(50) NOT NULL COMMENT '网站名称',"
                + "`url` VARCHAR(300) NOT NULL COMMENT '网址',"
                + "`sort` INT NOT NULL DEFAULT 0 COMMENT '排序，小的在前',"
                + "`is_visible` TINYINT NOT NULL DEFAULT 1 COMMENT '是否在网站上显示',"
                + " PRIMARY KEY (`id`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='友情链接'";
    }
}
