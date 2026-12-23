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
 * 数据库升级第 6 号：每个站点的访客记录表多一列"浏览器的身份标识"（user_agent），真实访客的访问日志里要看。
 * 新建的站点建表时直接带上，这里给已有的站点补上，已经有这一列的跳过；以前的记录这一列是空的。
 * 访客记录表的名字每个站点都不一样，写不成固定的 .sql 文件，所以用程序来做。
 * 程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 */
@Component
public class VisitUserAgentMigration implements JavaMigration {

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("6");
    }

    @Override
    public String getDescription() {
        return "visit user agent";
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
        for (String table : visitTables(connection)) {
            if (count(connection, "SELECT COUNT(*) FROM information_schema.tables"
                    + " WHERE table_schema = DATABASE() AND table_name = ?", table, null) == 0) {
                continue;
            }
            if (count(connection, "SELECT COUNT(*) FROM information_schema.columns"
                    + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", table,
                    SiteTableSql.VISIT_USER_AGENT_COLUMN) == 0) {
                execute(connection, SiteTableSql.addVisitUserAgent(table));
            }
        }
    }

    /** 全部站点的访客记录表 */
    private List<String> visitTables(Connection connection) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, domain FROM sys_site ORDER BY id");
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                tables.add(SiteTableSql.visitTable(SitePrefix.of(result.getInt(1), result.getString(2))));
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
