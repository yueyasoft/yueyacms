package com.kaifa.cms.content.field;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

/**
 * 数据库更新第 5 号：已有的栏目数据表补上 category_id（内容属于哪个栏目）这一列和以它开头的三个索引。
 * 二级栏目上线后，下级栏目和上级共用一个表，靠这一列分开；新建的栏目表本来就有（见 TableSql.createTable），
 * 这里只补以前建的老表。每张表里原有的内容都记到这张表的大栏目名下（那时还没有下级栏目）。
 * 补完以后老表和新建的表结构一模一样。程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 * 栏目表是程序现建的，表名不固定，写不成固定的 .sql 文件，所以用程序来做。
 */
@Component
public class ContentCategoryColumnMigration implements JavaMigration {

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("5");
    }

    @Override
    public String getDescription() {
        return "content category id";
    }

    @Override
    public Integer getChecksum() {
        return null;
    }

    @Override
    public boolean canExecuteInTransaction() {
        // 改表结构的语句在 MySQL 里不能撤回，放不进事务
        return false;
    }

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        for (Map.Entry<String, Integer> entry : topTables(connection).entrySet()) {
            String table = TableSql.table(entry.getKey());
            if (!tableExists(connection, table)) {
                continue;
            }
            List<String> changes = new ArrayList<>();
            boolean addColumn = !columnExists(connection, table);
            if (addColumn) {
                changes.add("ADD COLUMN `" + TableSql.CATEGORY_COLUMN + "` " + TableSql.CATEGORY_COLUMN_DEFINITION
                        + " AFTER `id`");
            }
            for (Map.Entry<String, String> index : TableSql.LIST_INDEXES.entrySet()) {
                String firstColumn = firstColumnOf(connection, table, index.getKey());
                if (TableSql.CATEGORY_COLUMN.equals(firstColumn)) {
                    continue;
                }
                if (firstColumn != null) {
                    changes.add("DROP INDEX `" + index.getKey() + "`");
                }
                changes.add("ADD KEY `" + index.getKey() + "` (" + index.getValue() + ")");
            }
            if (changes.isEmpty()) {
                continue;
            }
            // 栏目字段的索引（比如产品的价格）在新建的表里排在上面三个后面，这里也挪到后面，和新建的表一模一样
            for (String column : fieldIndexColumns(connection, table)) {
                String index = TableSql.indexName(column);
                changes.add("DROP INDEX `" + index + "`");
                changes.add("ADD INDEX `" + index + "` (`" + column + "`)");
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE `" + table + "` " + String.join(", ", changes));
            }
            if (addColumn) {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE `" + table + "` SET `" + TableSql.CATEGORY_COLUMN + "` = ?")) {
                    update.setInt(1, entry.getValue());
                    update.executeUpdate();
                }
            }
        }
    }

    /** 大栏目的数据表：表名 → 大栏目的编号 */
    private Map<String, Integer> topTables(Connection connection) throws SQLException {
        Map<String, Integer> tables = new LinkedHashMap<>();
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT id, table_name FROM cms_category WHERE parent_id = 0 ORDER BY id")) {
            while (result.next()) {
                tables.putIfAbsent(result.getString("table_name"), result.getInt("id"));
            }
        }
        return tables;
    }

    private boolean tableExists(Connection connection, String table) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM information_schema.tables"
                + " WHERE table_schema = DATABASE() AND table_name = ?", table) > 0;
    }

    private boolean columnExists(Connection connection, String table) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM information_schema.columns"
                + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = '"
                + TableSql.CATEGORY_COLUMN + "'", table) > 0;
    }

    /** 表上给栏目字段建的索引（idx_field_字段名）对应的字段，按索引在表里的先后 */
    private List<String> fieldIndexColumns(Connection connection, String table) throws SQLException {
        List<String> columns = new ArrayList<>();
        String prefix = TableSql.indexName("x").substring(0, TableSql.indexName("x").length() - 1);
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SHOW INDEX FROM `" + table + "`")) {
            while (result.next()) {
                String index = result.getString("Key_name");
                if (result.getInt("Seq_in_index") == 1 && index.startsWith(prefix)) {
                    columns.add(result.getString("Column_name"));
                }
            }
        }
        return columns;
    }

    /** 索引的第一列；没有这个索引返回 null */
    private String firstColumnOf(Connection connection, String table, String index) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT column_name"
                + " FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = ?"
                + " AND index_name = ? AND seq_in_index = 1")) {
            statement.setString(1, table);
            statement.setString(2, index);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }

    private int count(Connection connection, String sql, String table) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }
}
