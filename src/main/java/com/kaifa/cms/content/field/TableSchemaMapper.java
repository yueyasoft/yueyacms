package com.kaifa.cms.content.field;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 查看和改动数据表结构用的数据库操作。只给 TableSchema 用：
 * 这里的表名和语句是直接拼进去的，必须是 TableSql 检查过名字、拼好的语句。
 */
@Mapper
public interface TableSchemaMapper {

    @Select("SELECT COUNT(*) FROM information_schema.tables"
            + " WHERE table_schema = DATABASE() AND table_name = #{table}")
    int countTable(@Param("table") String table);

    @Select("SELECT COUNT(*) FROM information_schema.columns"
            + " WHERE table_schema = DATABASE() AND table_name = #{table} AND column_name = #{column}")
    int countColumn(@Param("table") String table, @Param("column") String column);

    @Select("SELECT COUNT(*) FROM information_schema.statistics"
            + " WHERE table_schema = DATABASE() AND table_name = #{table} AND index_name = #{index}")
    int countIndex(@Param("table") String table, @Param("index") String index);

    /** 表里全部的列名，按表里的顺序 */
    @Select("SELECT column_name FROM information_schema.columns"
            + " WHERE table_schema = DATABASE() AND table_name = #{table} ORDER BY ordinal_position")
    List<String> columns(@Param("table") String table);

    /** 表里有内容返回 1，一条都没有返回 0。只看第一条，表再大也很快 */
    @Select("SELECT COUNT(*) FROM (SELECT 1 FROM `${table}` LIMIT 1) first_row")
    int countFirstRow(@Param("table") String table);

    /** 表里属于某个栏目的内容有多少条。只看有没有，数到一条就停 */
    @Select("SELECT COUNT(*) FROM (SELECT 1 FROM `${table}` WHERE category_id = #{categoryId} LIMIT 1) first_row")
    int countCategoryRows(@Param("table") String table, @Param("categoryId") int categoryId);

    /** 执行一条改动表结构的语句 */
    @Update("${statement}")
    void execute(@Param("statement") String statement);
}
