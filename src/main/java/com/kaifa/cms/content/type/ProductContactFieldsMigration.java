package com.kaifa.cms.content.type;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.field.CategoryFieldService;
import com.kaifa.cms.content.field.TableSql;

/**
 * 数据库升级第 2 号：产品类型加了"联系电话""公司地址"两个字段（见 BuiltInCategoryTypes），给已有的产品栏目补上。
 * 每个产品大栏目：内容表加两列，字段清单（cms_category_field）加两条。下级栏目和上级共用表和字段，不用单独补。
 * 加列用的是新建栏目时同一句建列语句（TableSql.addColumn），字段的默认值也走同一个检查（CategoryFieldService.normalize），
 * 所以补完以后老栏目和新建的产品栏目一模一样。已经有的列、已经记了的字段跳过。
 * 内容表的名字每个站点、每个栏目都不一样，写不成固定的 .sql 文件，所以用程序来做。
 * 程序启动时自动执行一次，执行过的记在 flyway_schema_history 里，不会再执行。
 */
@Component
public class ProductContactFieldsMigration implements JavaMigration {

    private static final List<String> NEW_FIELDS = List.of(BuiltInCategoryTypes.PRODUCT_CONTACT_PHONE,
            BuiltInCategoryTypes.PRODUCT_COMPANY_ADDRESS);

    private final BuiltInCategoryTypes builtInTypes;

    public ProductContactFieldsMigration(BuiltInCategoryTypes builtInTypes) {
        this.builtInTypes = builtInTypes;
    }

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("2");
    }

    @Override
    public String getDescription() {
        return "product contact fields";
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
        List<TypeField> fields = builtInTypes.find(BuiltInCategoryTypes.PRODUCT_CODE).getFields().stream()
                .filter(field -> NEW_FIELDS.contains(field.getCode()))
                .toList();
        for (Map.Entry<Integer, String> category : productCategories(connection).entrySet()) {
            String table = TableSql.table(category.getValue());
            if (!tableExists(connection, table)) {
                continue;
            }
            for (TypeField typeField : fields) {
                CategoryField field = typeField.toCategoryField(category.getKey());
                CategoryFieldService.normalize(field);
                if (!columnExists(connection, table, field.getCode())) {
                    execute(connection, TableSql.addColumn(table, field));
                }
                if (field.isIndexed() && !indexExists(connection, table, TableSql.indexName(field.getCode()))) {
                    execute(connection, TableSql.addIndex(table, field.getCode()));
                }
                if (!fieldRecorded(connection, category.getKey(), field.getCode())) {
                    insertField(connection, field);
                }
            }
        }
    }

    /** 产品类型的大栏目：栏目编号 → 内容表 */
    private Map<Integer, String> productCategories(Connection connection) throws SQLException {
        Map<Integer, String> categories = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, table_name FROM cms_category WHERE type_code = ? AND parent_id = 0 ORDER BY id")) {
            statement.setString(1, BuiltInCategoryTypes.PRODUCT_CODE);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    categories.put(result.getInt("id"), result.getString("table_name"));
                }
            }
        }
        return categories;
    }

    /** 记下字段的定义，和新建栏目时记的一样（CategoryFieldMapper.insert） */
    private void insertField(Connection connection, CategoryField field) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO cms_category_field"
                + " (category_id, code, name, field_type, required, max_length, decimal_scale, options, hint, indexed, sort)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            statement.setInt(1, field.getCategoryId());
            statement.setString(2, field.getCode());
            statement.setString(3, field.getName());
            statement.setString(4, field.getFieldType().name());
            statement.setBoolean(5, field.isRequired());
            setNullableInt(statement, 6, field.getMaxLength());
            setNullableInt(statement, 7, field.getDecimalScale());
            statement.setString(8, field.getOptions());
            statement.setString(9, field.getHint());
            statement.setBoolean(10, field.isIndexed());
            statement.setInt(11, field.getSort());
            statement.executeUpdate();
        }
    }

    private void setNullableInt(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private boolean tableExists(Connection connection, String table) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM information_schema.tables"
                + " WHERE table_schema = DATABASE() AND table_name = ?", table) > 0;
    }

    private boolean columnExists(Connection connection, String table, String column) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM information_schema.columns"
                + " WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", table, column) > 0;
    }

    private boolean indexExists(Connection connection, String table, String index) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM information_schema.statistics"
                + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?", table, index) > 0;
    }

    private boolean fieldRecorded(Connection connection, int categoryId, String code) throws SQLException {
        return count(connection, "SELECT COUNT(*) FROM cms_category_field WHERE category_id = ? AND code = ?",
                categoryId, code) > 0;
    }

    private int count(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }
}
