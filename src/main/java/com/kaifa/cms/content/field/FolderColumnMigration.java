package com.kaifa.cms.content.field;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

/**
 * 数据库升级第 4 号：每个栏目的内容表多一列"目录名"（folder）和它的索引，专题内容用它记自己发布在哪个目录下
 * （见 TableSql.FOLDER_COLUMN）。新建的栏目建表时直接带上，这里给已有的每个大栏目的表补上；
 * 下级栏目和上级共用一张表，不用单独补。已经有这一列、这个索引的跳过。
 * 内容表的名字每个站点、每个栏目都不一样，写不成固定的 .sql 文件，所以用程序来做。
 * 程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 */
@Component
public class FolderColumnMigration implements JavaMigration {

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("4");
    }

    @Override
    public String getDescription() {
        return "content folder column";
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
        for (String name : contentTables(connection)) {
            String table = TableSql.table(name);
            if (!exists(connection, "SELECT COUNT(*) FROM information_schema.tables"
                    + " WHERE table_schema = DATABASE() AND table_name = ?", table, null)) {
                continue;
            }
            if (!exists(connection, "SELECT COUNT(*) FROM information_schema.columns"
                    + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", table,
                    TableSql.FOLDER_COLUMN)) {
                execute(connection, TableSql.addFolderColumn(table));
            }
            if (!exists(connection, "SELECT COUNT(*) FROM information_schema.statistics"
                    + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?", table,
                    TableSql.FOLDER_INDEX)) {
                execute(connection, TableSql.addFolderIndex(table));
            }
        }
    }

    /** 全部大栏目的内容表 */
    private List<String> contentTables(Connection connection) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT table_name FROM cms_category WHERE parent_id = 0 ORDER BY id");
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                tables.add(result.getString(1));
            }
        }
        return tables;
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** second 是 null 时语句里只有一个问号 */
    private boolean exists(Connection connection, String sql, String first, String second) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            if (second != null) {
                statement.setString(2, second);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1) > 0;
            }
        }
    }
}
