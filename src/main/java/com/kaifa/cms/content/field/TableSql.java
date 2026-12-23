package com.kaifa.cms.content.field;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.kaifa.cms.system.site.SitePrefix;

/**
 * 栏目数据表的样子，以及建表、改表用的语句怎么写。全程序只有这里知道栏目数据表长什么样。
 * 这里只拼语句、不连数据库，由 TableSchema 拿去执行。
 * 表名、字段名拼进语句之前都在这里检查过，只允许小写字母、数字、下划线。
 */
public final class TableSql {

    /** 数据库规定表名最长 64 个字符 */
    public static final int TABLE_NAME_MAX_LENGTH = 64;
    private static final Pattern TABLE_NAME = Pattern.compile("[a-z0-9][a-z0-9_]{0,63}");
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z][a-z0-9_]{0,63}");
    private static final String INDEX_PREFIX = "idx_field_";

    /**
     * 后来补上的固定字段：字段名 → 它在数据库里的样子。新建栏目的表时直接带上。
     * 以后再加固定字段，加在这里，并写一个新的数据库更新去补已有栏目的表。
     */
    public static final Map<String, String> EXTRA_FIXED_COLUMNS = extraFixedColumns();

    /** 内容属于哪个栏目的那一列：下级栏目和上级共用一个表，靠它分开 */
    public static final String CATEGORY_COLUMN = "category_id";
    public static final String CATEGORY_COLUMN_DEFINITION =
            "INT NOT NULL DEFAULT 0 COMMENT '内容属于哪个栏目（下级栏目和上级共用一个表，靠它分开）'";

    /** 专题内容的目录名那一列（网址 /栏目/目录名/ 里的目录名），别的类型的内容这一列是空的 */
    public static final String FOLDER_COLUMN = "folder";
    public static final String FOLDER_COLUMN_DEFINITION = "VARCHAR(60) DEFAULT NULL COMMENT '专题内容的目录名'";
    public static final String FOLDER_INDEX = "idx_folder";
    public static final String FOLDER_INDEX_COLUMNS = "`category_id`, `folder`";

    /**
     * 栏目数据表上给列表和调用内容用的索引：名字 → 包含的列。都以 category_id 开头，只在一个栏目的内容里排。
     * 建表时照这里建；以后改了，要再写一个数据库更新（Java 写的升级步骤）把已有的表也改成这样
     */
    public static final Map<String, String> LIST_INDEXES = listIndexes();

    /** 每个栏目数据表都有的字段。栏目自己加的字段不能和它们重名 */
    public static final Set<String> FIXED_COLUMNS = fixedColumns();

    private TableSql() {
    }

    /**
     * 栏目的数据表叫什么：站点前缀（域名）_栏目英文代号，里面的点和短横线都换成下划线。
     * 例如域名 www.example.com 的栏目 xinwen，表名是 www_example_com_xinwen。
     * 算出来的名字可能超过 TABLE_NAME_MAX_LENGTH，也可能和已有的表重名，用之前要先检查。
     */
    public static String tableName(String sitePrefix, String categoryCode) {
        return SitePrefix.forTableName(sitePrefix + "_" + categoryCode);
    }

    /**
     * 建一张栏目数据表：只有每个栏目都有的那些字段，栏目自己的字段以后一个一个加。
     * 下级栏目和上级共用一个表，每条内容用 category_id 记着自己属于哪个栏目。
     * 列表索引和列表的排法一致（一个栏目的已发布内容里：置顶在前、排序数字小的在前、新发布的在前），内容再多列表也不慢。
     * 另外两个索引给模板里调用内容用：一个栏目已发布的内容里按发布时间取最新的、按浏览量取最热的。
     */
    public static String createTable(String table) {
        return "CREATE TABLE IF NOT EXISTS " + quote(table(table)) + " ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '内容编号',"
                + "`" + CATEGORY_COLUMN + "` " + CATEGORY_COLUMN_DEFINITION + ","
                + "`title` VARCHAR(200) NOT NULL COMMENT '标题',"
                + "`summary` VARCHAR(500) DEFAULT NULL COMMENT '摘要',"
                + "`cover` VARCHAR(300) DEFAULT NULL COMMENT '缩略图地址',"
                + "`author` VARCHAR(50) DEFAULT NULL COMMENT '作者',"
                + "`status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0 草稿，1 已发布，2 已下线，3 待审核，4 在回收站',"
                + "`is_top` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶',"
                + "`sort` INT NOT NULL DEFAULT 0 COMMENT '排序，数字小的在前',"
                + "`publish_at` DATETIME DEFAULT NULL COMMENT '发布时间',"
                + "`views` BIGINT NOT NULL DEFAULT 0 COMMENT '浏览量',"
                + "`created_by` BIGINT DEFAULT NULL COMMENT '创建人',"
                + "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',"
                + "`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
                + " COMMENT '修改时间',"
                + extraColumnDefinitions()
                + " PRIMARY KEY (`id`),"
                + String.join(",", LIST_INDEXES.entrySet().stream()
                        .map(index -> " KEY " + quote(index.getKey()) + " (" + index.getValue() + ")").toList())
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
    }

    private static Map<String, String> listIndexes() {
        Map<String, String> indexes = new LinkedHashMap<>();
        indexes.put("idx_list", "`category_id`, `status`, `is_top` DESC, `sort`, `publish_at` DESC, `id` DESC");
        indexes.put("idx_latest", "`category_id`, `status`, `publish_at`");
        indexes.put("idx_hot", "`category_id`, `status`, `views`");
        // 第 4 号数据库升级加的：专题内容按目录名查重
        indexes.put(FOLDER_INDEX, FOLDER_INDEX_COLUMNS);
        return Collections.unmodifiableMap(indexes);
    }

    private static Map<String, String> extraFixedColumns() {
        Map<String, String> columns = new LinkedHashMap<>();
        columns.put("short_title", "VARCHAR(100) DEFAULT NULL COMMENT '短标题'");
        columns.put("seo_title", "VARCHAR(200) DEFAULT NULL COMMENT '网页标题'");
        columns.put("keywords", "VARCHAR(300) DEFAULT NULL COMMENT '关键词'");
        columns.put("description", "VARCHAR(500) DEFAULT NULL COMMENT '描述'");
        columns.put("source", "VARCHAR(100) DEFAULT NULL COMMENT '来源'");
        columns.put("source_url", "VARCHAR(500) DEFAULT NULL COMMENT '来源网址'");
        columns.put("is_recommend", "TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否推荐'");
        columns.put("is_headline", "TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否头条'");
        columns.put("redirect_url", "VARCHAR(500) DEFAULT NULL COMMENT '跳转网址'");
        // 第 4 号数据库升级加的，已有栏目的表由 FolderColumnMigration 补上
        columns.put(FOLDER_COLUMN, FOLDER_COLUMN_DEFINITION);
        return Collections.unmodifiableMap(columns);
    }

    private static Set<String> fixedColumns() {
        Set<String> columns = new HashSet<>(Set.of("id", CATEGORY_COLUMN, "title", "summary", "cover", "author",
                "status",
                "is_top", "sort", "publish_at", "views", "created_by", "created_at", "updated_at"));
        columns.addAll(EXTRA_FIXED_COLUMNS.keySet());
        return Collections.unmodifiableSet(columns);
    }

    private static String extraColumnDefinitions() {
        StringBuilder definitions = new StringBuilder();
        EXTRA_FIXED_COLUMNS.forEach((name, definition) ->
                definitions.append(quote(name)).append(' ').append(definition).append(','));
        return definitions.toString();
    }

    public static String renameTable(String from, String to) {
        return "RENAME TABLE " + quote(table(from)) + " TO " + quote(table(to));
    }

    public static String dropTable(String table) {
        return "DROP TABLE IF EXISTS " + quote(table(table));
    }

    public static String addColumn(String table, CategoryField field) {
        return "ALTER TABLE " + quote(table(table)) + " ADD COLUMN " + columnDefinition(field);
    }

    /** 给已有的栏目数据表补上目录名那一列（数据库升级用） */
    public static String addFolderColumn(String table) {
        return "ALTER TABLE " + quote(table(table)) + " ADD COLUMN " + quote(FOLDER_COLUMN) + " "
                + FOLDER_COLUMN_DEFINITION;
    }

    /** 给已有的栏目数据表补上目录名的索引（数据库升级用） */
    public static String addFolderIndex(String table) {
        return "ALTER TABLE " + quote(table(table)) + " ADD INDEX " + quote(FOLDER_INDEX) + " ("
                + FOLDER_INDEX_COLUMNS + ")";
    }

    public static String addIndex(String table, String column) {
        return "ALTER TABLE " + quote(table(table))
                + " ADD INDEX " + quote(indexName(column)) + " (" + quote(column(column)) + ")";
    }

    /** 给某个字段建的索引叫什么 */
    public static String indexName(String column) {
        return INDEX_PREFIX + column(column);
    }

    /**
     * 检查表名只含小写字母、数字、下划线，不合规则就拒绝。
     * 这里只管名字的写法；"这张表是不是某个栏目的"由调用的地方保证：
     * 表名都取自栏目记录，新建和改名之前都先确认数据库里没有同名的表。
     */
    public static String table(String table) {
        if (table == null || !TABLE_NAME.matcher(table).matches()) {
            throw new IllegalArgumentException("表名不合规则：" + table);
        }
        return table;
    }

    /** 检查是不是栏目自己加的字段的名字：合规则，而且不和固定字段重名 */
    public static String column(String column) {
        if (column == null || !IDENTIFIER.matcher(column).matches() || FIXED_COLUMNS.contains(column)) {
            throw new IllegalArgumentException("字段名不合规则：" + column);
        }
        return column;
    }

    private static String columnDefinition(CategoryField field) {
        return quote(column(field.getCode())) + " " + field.getFieldType().columnType(field)
                + " NULL COMMENT '" + commentText(field.getName()) + "'";
    }

    private static String quote(String identifier) {
        return "`" + identifier + "`";
    }

    /** 字段名称要写进数据库字段的备注里：去掉引号、反斜杠和看不见的控制字符，免得把语句弄坏 */
    private static String commentText(String text) {
        return text == null ? "" : text.replaceAll("['\"\\\\\\p{Cntrl}]", "");
    }
}
