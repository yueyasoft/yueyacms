package com.kaifa.cms.content.tag;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentRef;

/**
 * 标签（站点自己的标签表，只存标签的名称）以及"哪条内容打了哪些标签"（站点自己的标签关系表）的数据库读写。
 * 参数 tags 是站点的标签表，relation 是站点的标签关系表。表名是直接拼进语句的，必须从 SiteTables 拿。
 */
@Mapper
public interface TagMapper {

    @Select("SELECT COUNT(*) FROM `${tags}`")
    long count(@Param("tags") String tags);

    /** 后台列表用：一页标签，连同每个标签有多少条内容，新建的在前 */
    @Select("SELECT t.id, t.name,"
            + " (SELECT COUNT(*) FROM `${relation}` c WHERE c.tag_id = t.id) AS content_count"
            + " FROM `${tags}` t ORDER BY t.id DESC LIMIT #{offset}, #{limit}")
    List<Tag> findPage(@Param("tags") String tags, @Param("relation") String relation,
            @Param("offset") int offset, @Param("limit") int limit);

    /** 站点的全部标签 */
    @Select("SELECT id, name FROM `${tags}` ORDER BY id")
    List<Tag> findAll(@Param("tags") String tags);

    @Select("SELECT id, name FROM `${tags}` WHERE id = #{id}")
    Tag findById(@Param("tags") String tags, @Param("id") long id);

    @Select("SELECT id, name FROM `${tags}` WHERE name = #{name}")
    Tag findByName(@Param("tags") String tags, @Param("name") String name);

    /** 新建标签；已经有同名的就什么都不做 */
    @Insert("INSERT IGNORE INTO `${tags}` (name) VALUES (#{name})")
    void insertIfMissing(@Param("tags") String tags, @Param("name") String name);

    @Update("UPDATE `${tags}` SET name = #{name} WHERE id = #{id}")
    int rename(@Param("tags") String tags, @Param("id") long id, @Param("name") String name);

    @Delete("DELETE FROM `${tags}` WHERE id = #{id}")
    int delete(@Param("tags") String tags, @Param("id") long id);

    /** 一条内容的全部标签，按打标签时的先后 */
    @Select("SELECT t.id, t.name FROM `${relation}` c JOIN `${tags}` t ON t.id = c.tag_id"
            + " WHERE c.category_id = #{categoryId} AND c.content_id = #{contentId} ORDER BY t.id")
    List<Tag> findByContent(@Param("tags") String tags, @Param("relation") String relation,
            @Param("categoryId") int categoryId, @Param("contentId") long contentId);

    /**
     * 一批内容各自的全部标签，每行是 content_id（内容编号）、id、name（标签），
     * 按内容编号、再按打标签时的先后排（和 findByContent 一样）。contentIds 不能是空的
     */
    @Select("<script>SELECT c.content_id, t.id, t.name FROM `${relation}` c JOIN `${tags}` t ON t.id = c.tag_id"
            + " WHERE c.category_id = #{categoryId} AND c.content_id IN"
            + " <foreach collection='contentIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + " ORDER BY c.content_id, t.id</script>")
    List<Map<String, Object>> findByContents(@Param("tags") String tags, @Param("relation") String relation,
            @Param("categoryId") int categoryId, @Param("contentIds") Collection<Long> contentIds);

    /** 给一条内容打上这些标签。tagIds 不能是空的 */
    @Insert("<script>INSERT IGNORE INTO `${relation}` (tag_id, category_id, content_id) VALUES"
            + "<foreach collection='tagIds' item='tagId' separator=','>(#{tagId}, #{categoryId}, #{contentId})</foreach>"
            + "</script>")
    void insertRelations(@Param("relation") String relation, @Param("categoryId") int categoryId,
            @Param("contentId") long contentId, @Param("tagIds") Collection<Long> tagIds);

    /** 去掉一条内容的全部标签 */
    /** 内容移到了别的栏目：它的标签关系跟着换成新的栏目和编号 */
    @Update("UPDATE `${relation}` SET category_id = #{toCategoryId}, content_id = #{toContentId}"
            + " WHERE category_id = #{fromCategoryId} AND content_id = #{fromContentId}")
    void moveContentRelations(@Param("relation") String relation, @Param("fromCategoryId") int fromCategoryId,
            @Param("fromContentId") long fromContentId, @Param("toCategoryId") int toCategoryId,
            @Param("toContentId") long toContentId);

    @Delete("DELETE FROM `${relation}` WHERE category_id = #{categoryId} AND content_id = #{contentId}")
    void deleteRelationsByContent(@Param("relation") String relation, @Param("categoryId") int categoryId,
            @Param("contentId") long contentId);

    /** 去掉一个标签和所有内容的关系 */
    @Delete("DELETE FROM `${relation}` WHERE tag_id = #{tagId}")
    void deleteRelationsByTag(@Param("relation") String relation, @Param("tagId") long tagId);

    /** 把一个标签下的内容全部并到另一个标签下（两个标签改成同名时用） */
    @Update("UPDATE IGNORE `${relation}` SET tag_id = #{toTagId} WHERE tag_id = #{fromTagId}")
    void moveRelations(@Param("relation") String relation, @Param("fromTagId") long fromTagId,
            @Param("toTagId") long toTagId);

    /**
     * 前台按标签找内容共用的部分：打了这个标签、已发布、在指定的几个栏目里的内容。
     * 发没发布、什么时候发布的记在各栏目自己的数据表里，所以一个栏目查一次，再合到一起。
     */
    String PUBLISHED_WITH_TAG = " FROM (<foreach collection='categories' item='category' separator=' UNION ALL '>"
            + "SELECT c.category_id, c.content_id, t.publish_at FROM `${relation}` c"
            + " JOIN `${category.tableName}` t ON t.id = c.content_id AND t.category_id = c.category_id"
            + " WHERE c.tag_id = #{tagId} AND c.category_id = #{category.id}"
            + " AND t.status = " + Content.STATUS_PUBLISHED
            + "</foreach>) found";

    /** 符合条件的内容有多少条。categories 不能是空的 */
    @Select("<script>SELECT COUNT(*)" + PUBLISHED_WITH_TAG + "</script>")
    long countPublished(@Param("relation") String relation, @Param("tagId") long tagId,
            @Param("categories") Collection<Category> categories);

    /** 符合条件的内容各在哪个栏目、是第几号，新发布的在前。categories 不能是空的 */
    @Select("<script>SELECT category_id, content_id" + PUBLISHED_WITH_TAG
            + " ORDER BY publish_at DESC, content_id DESC LIMIT #{offset}, #{limit}</script>")
    List<ContentRef> findPublishedPage(@Param("relation") String relation, @Param("tagId") long tagId,
            @Param("categories") Collection<Category> categories, @Param("offset") int offset,
            @Param("limit") int limit);
}
