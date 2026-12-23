package com.kaifa.cms.stat;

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

import com.kaifa.cms.content.field.SiteTableSql;
import com.kaifa.cms.system.site.SitePrefix;

/**
 * 数据库升级第 5 号：统计菜单从六个改成两个（真实访客、爬虫）。
 * 一是把角色权限里那四个已经没有的菜单代号删掉；
 * 二是给每个站点的访问日志表补上"哪家蜘蛛 + 时间"的索引（新建的站点建表时直接带上），已经有的跳过。
 * 访问日志表的名字每个站点都不一样，写不成固定的 .sql 文件，所以用程序来做。
 * 程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 */
@Component
public class StatMigration implements JavaMigration {

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("5");
    }

    @Override
    public String getDescription() {
        return "stat two menus";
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
        execute(connection, "DELETE FROM sys_role_module WHERE module_code IN"
                + " ('stat-source', 'stat-page', 'stat-region', 'stat-log')");
        for (String table : accessLogTables(connection)) {
            if (count(connection, "SELECT COUNT(*) FROM information_schema.tables"
                    + " WHERE table_schema = DATABASE() AND table_name = ?", table, null) == 0) {
                continue;
            }
            if (count(connection, "SELECT COUNT(*) FROM information_schema.statistics"
                    + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?", table,
                    SiteTableSql.ACCESS_SPIDER_INDEX) == 0) {
                execute(connection, SiteTableSql.addAccessSpiderIndex(table));
            }
        }
    }

    /** 全部站点的访问日志表 */
    private List<String> accessLogTables(Connection connection) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, domain FROM sys_site ORDER BY id");
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                tables.add(SiteTableSql.accessLogTable(SitePrefix.of(result.getInt(1), result.getString(2))));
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
    private int count(Connection connection, String sql, String first, String second) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            if (second != null) {
                statement.setString(2, second);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }
}
