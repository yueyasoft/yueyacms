package com.kaifa.cms.content.link;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 读写站点自己的友情链接表。参数 table 是表名，是直接拼进语句的，必须来自 SiteTables。
 */
@Mapper
public interface LinkMapper {

    String COLUMNS = "id, name, url, sort, is_visible AS visible";
    String ORDER = " ORDER BY sort, id";

    /** 全部友情链接，显示的不显示的都有 */
    @Select("SELECT " + COLUMNS + " FROM `${table}`" + ORDER)
    List<Link> findAll(@Param("table") String table);

    /** 在网站上显示的友情链接 */
    @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE is_visible = 1" + ORDER)
    List<Link> findVisible(@Param("table") String table);

    @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE id = #{id}")
    Link findById(@Param("table") String table, @Param("id") long id);

    @Select("SELECT COUNT(*) FROM `${table}`")
    int count(@Param("table") String table);

    @Insert("INSERT INTO `${table}` (name, url, sort, is_visible)"
            + " VALUES (#{link.name}, #{link.url}, #{link.sort}, #{link.visible})")
    @Options(useGeneratedKeys = true, keyProperty = "link.id")
    void insert(@Param("table") String table, @Param("link") Link link);

    @Update("UPDATE `${table}` SET name = #{link.name}, url = #{link.url}, sort = #{link.sort},"
            + " is_visible = #{link.visible} WHERE id = #{link.id}")
    void update(@Param("table") String table, @Param("link") Link link);

    @Delete("DELETE FROM `${table}` WHERE id = #{id}")
    void delete(@Param("table") String table, @Param("id") long id);
}
