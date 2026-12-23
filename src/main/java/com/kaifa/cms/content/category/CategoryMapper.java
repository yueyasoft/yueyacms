package com.kaifa.cms.content.category;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 栏目的数据库读写（只管 cms_category 这张表，不管各栏目自己的数据表）。
 */
@Mapper
public interface CategoryMapper {

    /**
     * 读栏目时顺带取上级栏目的英文代号（拼网址要用）和调用栏目的英文代号（导出栏目时要写进包里），
     * 所以栏目表在语句里叫 c，上级叫 p，调用栏目叫 s
     */
    String COLUMNS = "c.id, c.site_id, c.parent_id, p.code AS parent_code, c.name, c.code, c.type_code, c.table_name,"
            + " c.title, c.keywords, c.description, c.sort, c.visible, c.page_size, c.list_template, c.detail_template,"
            + " c.source_category_id, s.code AS source_code"
            + " FROM cms_category c LEFT JOIN cms_category p ON p.id = c.parent_id"
            + " LEFT JOIN cms_category s ON s.id = c.source_category_id";

    /** 站点的全部栏目，按排序数字从小到大（上下级的先后由 CategoryService 再排） */
    @Select("SELECT " + COLUMNS + " WHERE c.site_id = #{siteId} ORDER BY c.sort, c.id")
    List<Category> findBySite(@Param("siteId") int siteId);

    @Select("SELECT " + COLUMNS + " WHERE c.id = #{id} AND c.site_id = #{siteId}")
    Category findById(@Param("siteId") int siteId, @Param("id") int id);

    /** 有几个下级栏目 */
    @Select("SELECT COUNT(*) FROM cms_category WHERE parent_id = #{id}")
    int countChildren(@Param("id") int id);

    /** 有几个专题栏目在调用这个栏目的内容 */
    @Select("SELECT COUNT(*) FROM cms_category WHERE source_category_id = #{id}")
    int countBySource(@Param("id") int id);

    /** 站点里用这个英文代号的栏目的编号，没有返回 null */
    @Select("SELECT id FROM cms_category WHERE site_id = #{siteId} AND code = #{code}")
    Integer findIdByCode(@Param("siteId") int siteId, @Param("code") String code);

    /** 上级栏目的数据表改了名：下级栏目跟着记上新表名 */
    @Update("UPDATE cms_category SET table_name = #{tableName} WHERE parent_id = #{parentId}")
    void updateChildrenTableName(@Param("parentId") int parentId, @Param("tableName") String tableName);

    /** 统计同一站点里用了这个英文代号的其他栏目数，excludeId 是要排除的栏目编号 */
    @Select("SELECT COUNT(*) FROM cms_category WHERE site_id = #{siteId} AND code = #{code} AND id <> #{excludeId}")
    int countByCode(@Param("siteId") int siteId, @Param("code") String code, @Param("excludeId") int excludeId);

    @Insert("INSERT INTO cms_category (site_id, parent_id, name, code, type_code, table_name, title, keywords,"
            + " description, sort, visible, page_size, list_template, detail_template, source_category_id)"
            + " VALUES (#{siteId}, #{parentId},"
            + " #{name}, #{code},"
            + " #{typeCode}, #{tableName}, #{title}, #{keywords}, #{description}, #{sort}, #{visible}, #{pageSize},"
            + " #{listTemplate}, #{detailTemplate}, #{sourceCategoryId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Category category);

    /** 修改栏目的设置。英文代号变了的话数据表也改了名，新表名一起记上。栏目类型和上级栏目建好后不能换，这里不改它 */
    @Update("UPDATE cms_category SET name = #{name}, code = #{code}, table_name = #{tableName}, title = #{title},"
            + " keywords = #{keywords}, description = #{description}, sort = #{sort}, visible = #{visible},"
            + " page_size = #{pageSize}, list_template = #{listTemplate}, detail_template = #{detailTemplate},"
            + " source_category_id = #{sourceCategoryId}"
            + " WHERE id = #{id} AND site_id = #{siteId}")
    int update(Category category);

    /** 模板改了名：用着它的栏目都记上新名字（列表模板和内容模板两处都换） */
    @Update("UPDATE cms_category SET"
            + " list_template = CASE WHEN list_template = #{from} THEN #{to} ELSE list_template END,"
            + " detail_template = CASE WHEN detail_template = #{from} THEN #{to} ELSE detail_template END"
            + " WHERE site_id = #{siteId} AND (list_template = #{from} OR detail_template = #{from})")
    void renameTemplate(@Param("siteId") int siteId, @Param("from") String from, @Param("to") String to);

    /** 栏目列表里点开关：只改"是否显示"，别的都不动 */
    @Update("UPDATE cms_category SET visible = #{visible} WHERE id = #{id} AND site_id = #{siteId}")
    int updateVisible(@Param("siteId") int siteId, @Param("id") int id, @Param("visible") boolean visible);

    /** 站点的前缀变了、数据表改了名以后，把新表名记上 */
    @Update("UPDATE cms_category SET table_name = #{tableName} WHERE id = #{id}")
    void updateTableName(@Param("id") int id, @Param("tableName") String tableName);

    @Delete("DELETE FROM cms_category WHERE id = #{id} AND site_id = #{siteId}")
    int delete(@Param("siteId") int siteId, @Param("id") int id);
}
