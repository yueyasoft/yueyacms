package com.kaifa.cms.content.field;

import java.util.List;

import org.springframework.stereotype.Component;

import com.kaifa.cms.content.category.Category;

/**
 * 改动各栏目数据表的结构：建表、删表、加字段、删字段、建索引。语句怎么写在 TableSql 里，这里负责执行。
 * 每个站点自己的那几张表（标签关系表、图片使用表、友情链接表，见 SiteTableSql）也在这里建、改名、删。
 * 每个动作都先看一眼数据库现在的样子，已经是想要的结果就什么都不做，
 * 所以上次做到一半出错的，再做一遍也不会出问题。
 * 改动表结构不能撤回，调用的地方要自己先做好各种检查。
 */
@Component
public class TableSchema {

    private final TableSchemaMapper schemaMapper;

    public TableSchema(TableSchemaMapper schemaMapper) {
        this.schemaMapper = schemaMapper;
    }

    /** 数据库里有没有叫这个名字的表（不管是不是栏目的） */
    public boolean tableExists(String table) {
        return schemaMapper.countTable(TableSql.table(table)) > 0;
    }

    /** 给栏目的数据表改名。只是换个名字，不搬数据，表再大也是一下子的事 */
    public void renameTable(String from, String to) {
        schemaMapper.execute(TableSql.renameTable(from, to));
    }

    /** 建一张栏目数据表，已经有了就不动 */
    public void createTable(String table) {
        schemaMapper.execute(TableSql.createTable(table));
    }

    /** 栏目的数据表里有没有内容。表已经不在了（导入失败撤回时先删表再删栏目）也算没有内容 */
    /** 表里全部的列名，按表里的顺序 */
    public List<String> columns(String table) {
        return schemaMapper.columns(TableSql.table(table));
    }

    public boolean hasRows(String table) {
        return tableExists(table) && schemaMapper.countFirstRow(TableSql.table(table)) > 0;
    }

    /**
     * 这个栏目里还有没有内容。下级栏目和上级共用一张表，只数属于自己的那些；
     * 表已经不在了（导入失败撤回时先删表再删栏目）也算没有内容
     */
    public boolean hasContent(Category category) {
        return tableExists(category.getTableName())
                && schemaMapper.countCategoryRows(TableSql.table(category.getTableName()), category.getId()) > 0;
    }

    public void dropTable(String table) {
        schemaMapper.execute(TableSql.dropTable(table));
    }

    /** 给栏目的数据表加上这个字段 */
    public void addColumn(String table, CategoryField field) {
        if (!columnExists(table, field.getCode())) {
            schemaMapper.execute(TableSql.addColumn(table, field));
        }
    }

    public void addIndex(String table, String column) {
        if (!indexExists(table, column)) {
            schemaMapper.execute(TableSql.addIndex(table, column));
        }
    }

    /** 建这个站点自己的几张表，已经有了就不动。sitePrefix 是站点的前缀 */
    public void createSiteTables(String sitePrefix) {
        SiteTableSql.createTables(sitePrefix).forEach(schemaMapper::execute);
    }

    /** 站点的前缀变了：把它自己的几张表改成新前缀开头。旧表不在（或者已经改过了）就直接按新名字建 */
    public void renameSiteTables(String oldPrefix, String newPrefix) {
        List<String> oldTables = SiteTableSql.tables(oldPrefix);
        List<String> newTables = SiteTableSql.tables(newPrefix);
        for (int i = 0; i < oldTables.size(); i++) {
            if (tableExists(oldTables.get(i)) && !tableExists(newTables.get(i))) {
                renameTable(oldTables.get(i), newTables.get(i));
            }
        }
        createSiteTables(newPrefix);
    }

    /** 站点被删除后，把它自己的几张表删掉 */
    public void dropSiteTables(String sitePrefix) {
        SiteTableSql.tables(sitePrefix).forEach(this::dropTable);
    }

    private boolean columnExists(String table, String column) {
        return schemaMapper.countColumn(TableSql.table(table), TableSql.column(column)) > 0;
    }

    private boolean indexExists(String table, String column) {
        return schemaMapper.countIndex(TableSql.table(table), TableSql.indexName(column)) > 0;
    }
}
