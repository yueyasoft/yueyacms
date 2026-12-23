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
 * 数据库升级第 7 号：统计页面改成"以前的日子读每日汇总表，今天直接算"以后要用的两处改动，给已有的站点补上
 * （新建的站点建表时直接就是这样），已经改过的跳过：
 * 访客记录表多一个"时间、访客、IP、是不是第一次来"的索引，原来只有时间的那个索引去掉；
 * 每日汇总表多一列"给人看的另一个说法"（label，存受访页面的标题），以前汇总的行这一列是空的。
 * 表的名字每个站点都不一样，写不成固定的 .sql 文件，所以用程序来做。
 * 程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 */
@Component
public class StatReportMigration implements JavaMigration {

    private static final String HAS_TABLE = "SELECT COUNT(*) FROM information_schema.tables"
            + " WHERE table_schema = DATABASE() AND table_name = ?";
    private static final String HAS_INDEX = "SELECT COUNT(*) FROM information_schema.statistics"
            + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?";
    private static final String HAS_COLUMN = "SELECT COUNT(*) FROM information_schema.columns"
            + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("7");
    }

    @Override
    public String getDescription() {
        return "stat report";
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
        for (String prefix : sitePrefixes(connection)) {
            String visit = SiteTableSql.visitTable(prefix);
            if (count(connection, HAS_TABLE, visit, null) > 0) {
                if (count(connection, HAS_INDEX, visit, SiteTableSql.VISIT_DAY_INDEX) == 0) {
                    execute(connection, SiteTableSql.addVisitDayIndex(visit));
                }
                if (count(connection, HAS_INDEX, visit, SiteTableSql.VISIT_TIME_INDEX) > 0) {
                    execute(connection, SiteTableSql.dropVisitTimeIndex(visit));
                }
            }
            String daily = SiteTableSql.statDailyTable(prefix);
            if (count(connection, HAS_TABLE, daily, null) > 0
                    && count(connection, HAS_COLUMN, daily, SiteTableSql.STAT_LABEL_COLUMN) == 0) {
                execute(connection, SiteTableSql.addStatLabel(daily));
            }
        }
    }

    /** 全部站点的表名前缀 */
    private List<String> sitePrefixes(Connection connection) throws SQLException {
        List<String> prefixes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, domain FROM sys_site ORDER BY id");
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                prefixes.add(SitePrefix.of(result.getInt(1), result.getString(2)));
            }
        }
        return prefixes;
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
