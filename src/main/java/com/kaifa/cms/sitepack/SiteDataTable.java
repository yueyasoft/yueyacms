package com.kaifa.cms.sitepack;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.content.field.TableSql;

/**
 * 整站导出、导入时直接读写数据库里的表：把一张表的全部数据读成"一行一个 Map"，
 * 或者把一行一行的数据原样插回去。栏目数据表的列是程序建的，这里不知道有哪些列，所以列名从查询结果里取。
 * <p>
 * 只给站点数据包用：表名都来自栏目记录或者站点自己的表名，拼进语句前在这里检查过，
 * 只允许小写字母、数字、下划线。值不拼进语句，照常由数据库驱动传进去。
 */
@Component
public class SiteDataTable {

    private static final Pattern TABLE_NAME = Pattern.compile("[a-z0-9][a-z0-9_]{0,63}");
    private static final Pattern COLUMN_NAME = Pattern.compile("[a-z0-9_]{1,64}");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int BATCH_SIZE = 500;

    private final DataSource dataSource;
    private final TableSchema schema;

    public SiteDataTable(DataSource dataSource, TableSchema schema) {
        this.dataSource = dataSource;
        this.schema = schema;
    }

    /** 一张表的全部数据 */
    public List<Map<String, String>> read(String table) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT * FROM `" + table(table) + "`")) {
            return readRows(statement, table);
        } catch (SQLException e) {
            throw new BusinessException("读取数据表 " + table + " 失败：" + e.getMessage());
        }
    }

    /** 栏目数据表里属于某个栏目的全部数据（大栏目和下级栏目共用一张表，按栏目分开导） */
    public List<Map<String, String>> readCategory(String table, int categoryId) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT * FROM `" + table(table) + "` WHERE category_id = ?")) {
            statement.setInt(1, categoryId);
            return readRows(statement, table);
        } catch (SQLException e) {
            throw new BusinessException("读取数据表 " + table + " 失败：" + e.getMessage());
        }
    }

    private List<Map<String, String>> readRows(PreparedStatement statement, String table) throws SQLException {
        try (ResultSet result = statement.executeQuery()) {
            ResultSetMetaData meta = result.getMetaData();
            int columns = meta.getColumnCount();
            List<Map<String, String>> rows = new ArrayList<>();
            while (result.next()) {
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 1; i <= columns; i++) {
                    row.put(meta.getColumnLabel(i), text(result.getObject(i)));
                }
                rows.add(row);
            }
            return rows;
        }
    }

    /** 把一行一行的数据原样插进表里，编号也照原样 */
    public void insert(String table, List<Map<String, String>> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        String validTable = table(table);
        Set<String> columns = new LinkedHashSet<>();
        for (Map<String, String> row : rows) {
            columns.addAll(row.keySet());
        }
        List<String> names = List.copyOf(columns);
        String sql = insertSql(validTable, names);
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int pending = 0;
                for (Map<String, String> row : rows) {
                    for (int i = 0; i < names.size(); i++) {
                        statement.setObject(i + 1, row.get(names.get(i)));
                    }
                    statement.addBatch();
                    if (++pending >= BATCH_SIZE) {
                        statement.executeBatch();
                        pending = 0;
                    }
                }
                if (pending > 0) {
                    statement.executeBatch();
                }
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
            connection.commit();
        } catch (SQLException e) {
            throw new BusinessException("写入数据表 " + validTable + " 失败：" + e.getMessage());
        }
    }

    /** 栏目数据表里属于某个栏目的有几条 */
    public int countCategory(String table, int categoryId) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM `" + table(table) + "` WHERE category_id = ?")) {
            statement.setInt(1, categoryId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException e) {
            throw new BusinessException("读取数据表 " + table + " 失败：" + e.getMessage());
        }
    }

    /** 一张表的行数 */
    public int count(String table) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM `" + table(table) + "`");
                ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        } catch (SQLException e) {
            throw new BusinessException("读取数据表 " + table + " 失败：" + e.getMessage());
        }
    }

    /** 删掉属于某个栏目的行（栏目数据表、标签关系、图片使用都有 category_id 这一列） */
    public void deleteCategory(String table, int categoryId) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM `" + table(table) + "` WHERE category_id = ?")) {
            statement.setInt(1, categoryId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new BusinessException("删除数据表 " + table + " 里的数据失败：" + e.getMessage());
        }
    }

    /** 清空一张表 */
    public void deleteAll(String table) {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM `" + table(table) + "`")) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new BusinessException("清空数据表 " + table + " 失败：" + e.getMessage());
        }
    }

    /** 插一行，编号由数据库新给，返回新编号（row 里不能带 id） */
    public long insertReturningId(String table, Map<String, String> row) {
        String validTable = table(table);
        List<String> names = List.copyOf(row.keySet());
        String sql = insertSql(validTable, names);
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < names.size(); i++) {
                statement.setObject(i + 1, row.get(names.get(i)));
            }
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new BusinessException("写入数据表 " + validTable + " 后没拿到新编号");
                }
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new BusinessException("写入数据表 " + validTable + " 失败：" + e.getMessage());
        }
    }

    private String insertSql(String validTable, List<String> names) {
        for (String name : names) {
            if (!COLUMN_NAME.matcher(name).matches()) {
                throw new BusinessException("数据表 " + validTable + " 里有一列的名字不合规则：" + name);
            }
        }
        String placeholders = String.join(",", Collections.nCopies(names.size(), "?"));
        return "INSERT INTO `" + validTable + "` ("
                + String.join(",", names.stream().map(name -> "`" + name + "`").toList())
                + ") VALUES (" + placeholders + ")";
    }

    /** 删掉一张表（导入前清掉站点原有的栏目数据表用），没有这张表就什么都不做 */
    public void dropTable(String table) {
        schema.dropTable(table);
    }

    /** 数据库里读出来的值写进包里时的样子：日期时间用文字，小数不用科学计数，其余照原样 */
    private String text(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().format(DATE_TIME);
        }
        if (value instanceof java.time.LocalDateTime dateTime) {
            return dateTime.format(DATE_TIME);
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof java.sql.Time time) {
            return time.toLocalTime().toString();
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (value instanceof Boolean flag) {
            return flag ? "1" : "0";
        }
        return String.valueOf(value);
    }

    private String table(String table) {
        if (table == null || !TABLE_NAME.matcher(table).matches()) {
            throw new IllegalArgumentException("表名不合规则：" + table);
        }
        return table;
    }
}
