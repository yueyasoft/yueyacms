package com.kaifa.cms.content.field;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 栏目字段定义的数据库读写（只管 cms_category_field 这张表，不管各栏目自己的数据表）。
 */
@Mapper
public interface CategoryFieldMapper {

    String COLUMNS = "id, category_id, code, name, field_type, required, max_length, decimal_scale, options, hint,"
            + " indexed, sort";

    /** 一个栏目的全部字段，按排序数字从小到大 */
    @Select("SELECT " + COLUMNS + " FROM cms_category_field WHERE category_id = #{categoryId} ORDER BY sort, id")
    List<CategoryField> findByCategory(@Param("categoryId") int categoryId);

    @Select("SELECT COUNT(*) FROM cms_category_field WHERE category_id = #{categoryId} AND code = #{code}")
    int countByCode(@Param("categoryId") int categoryId, @Param("code") String code);

    @Insert("INSERT INTO cms_category_field (category_id, code, name, field_type, required, max_length, decimal_scale,"
            + " options, hint, indexed, sort) VALUES (#{categoryId}, #{code}, #{name}, #{fieldType},"
            + " #{required}, #{maxLength}, #{decimalScale}, #{options}, #{hint}, #{indexed}, #{sort})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(CategoryField field);

    @Delete("DELETE FROM cms_category_field WHERE category_id = #{categoryId}")
    void deleteByCategory(@Param("categoryId") int categoryId);
}
