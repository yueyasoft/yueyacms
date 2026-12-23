package com.kaifa.cms.content.query;

import java.util.Collection;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentFilter;
import com.kaifa.cms.content.item.ContentRef;

/**
 * 模板调用内容时用的查询。直接查各栏目自己的数据表（按标签找时再加上站点自己的标签关系表），
 * 查出来的是"哪个栏目的第几号"，内容本身再由 ContentService 取。
 * 参数 table 是栏目的数据表，relation 是站点的标签关系表，表名是直接拼进语句的，必须来自栏目记录和 SiteTables。
 * 参数 q 是这次调用的全部条件，这里用到其中"只要有缩略图的、只要推荐的、只要头条的、只要置顶的"几项。
 */
@Mapper
public interface ContentQueryMapper {

    /** 一个栏目里查出来的每一行 */
    String REF_COLUMNS = "category_id, id AS content_id, publish_at, views";
    /** 只要这个栏目已发布的（大栏目和下级栏目共用一张表，靠 category_id 分开） */
    String PUBLISHED = " WHERE category_id = #{categoryId} AND status = " + Content.STATUS_PUBLISHED;
    /** 各查询共用的可选条件：只要有缩略图的、只要推荐的、只要头条的、只要置顶的 */
    String FLAG_FILTERS = "<if test='q.coverOnly'> AND cover IS NOT NULL</if>"
            + "<if test='q.recommendOnly'> AND is_recommend = 1</if>"
            + "<if test='q.headlineOnly'> AND is_headline = 1</if>"
            + "<if test='q.topOnly'> AND is_top = 1</if>";
    /** 在一个栏目里查时再加上：排除某一条 */
    String FILTERS = FLAG_FILTERS + "<if test='excludeId != null'> AND id &lt;&gt; #{excludeId}</if>";

    /** 一个栏目里最新发布的前几条 */
    @Select("<script>SELECT " + REF_COLUMNS + " FROM `${table}`" + PUBLISHED + FILTERS
            + " ORDER BY publish_at DESC, id DESC LIMIT #{limit}</script>")
    List<ContentRef> findLatest(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("q") ContentQuery q, @Param("excludeId") Long excludeId, @Param("limit") int limit);

    /** 一个栏目里浏览量最多的前几条 */
    @Select("<script>SELECT " + REF_COLUMNS + " FROM `${table}`" + PUBLISHED + FILTERS
            + " ORDER BY views DESC, id DESC LIMIT #{limit}</script>")
    List<ContentRef> findHottest(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("q") ContentQuery q, @Param("excludeId") Long excludeId, @Param("limit") int limit);

    /** 一个栏目里符合条件的全部已发布内容的编号，从小到大。整批生成时随机取内容用：读进内存一次，每页在内存里挑 */
    @Select("<script>SELECT id FROM `${table}`" + PUBLISHED + FLAG_FILTERS + " ORDER BY id</script>")
    List<Long> findPublishedIds(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("q") ContentQuery q);

    /** 一个栏目的数据表里最小的内容编号（不管发没发布）；一条都没有返回 null。随机取内容时用它定范围 */
    @Select("SELECT MIN(id) FROM `${table}` WHERE category_id = #{categoryId}")
    Long findMinId(@Param("table") String table, @Param("categoryId") int categoryId);

    /** 一个栏目的数据表里最大的内容编号（不管发没发布）；一条都没有返回 null */
    @Select("SELECT MAX(id) FROM `${table}` WHERE category_id = #{categoryId}")
    Long findMaxId(@Param("table") String table, @Param("categoryId") int categoryId);

    /** 一个栏目里编号不小于 fromId 的第一条已发布内容。随机取内容时用：随机挑一个编号，取它后面最近的那一条 */
    @Select("<script>SELECT " + REF_COLUMNS + " FROM `${table}`" + PUBLISHED + " AND id &gt;= #{fromId}" + FILTERS
            + " ORDER BY id LIMIT 1</script>")
    ContentRef findFirstFrom(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("fromId") long fromId, @Param("q") ContentQuery q, @Param("excludeId") Long excludeId);

    /**
     * 跨栏目搜索共用的部分：在指定的几个栏目里找，一个栏目查一次，再合到一起。
     * pattern 是模糊匹配的写法（前后带百分号，搜索词里的特殊符号已经处理过）。
     * filter 是 null 时是前台站内搜索：只要已发布的，只看标题；
     * 不是 null 时是后台全站内容：pattern 不是 null 才按标题和副标题找，按 filter 里的状态筛，没选状态时不含回收站里的。
     */
    String TITLE_MATCHES = " FROM (<foreach collection='categories' item='category' separator=' UNION ALL '>"
            + "SELECT #{category.id} AS category_id, id AS content_id, publish_at FROM `${category.tableName}`"
            + " WHERE category_id = #{category.id}"
            + "<choose><when test='filter == null'>"
            + " AND status = " + Content.STATUS_PUBLISHED + " AND title LIKE #{pattern}"
            + "</when><otherwise>"
            + "<if test='pattern != null'> AND (title LIKE #{pattern} OR short_title LIKE #{pattern})</if>"
            + "<if test='filter.status != null'> AND status = #{filter.status}</if>"
            + "<if test='filter.status == null'> AND status != " + Content.STATUS_DELETED + "</if>"
            + "</otherwise></choose>"
            + "</foreach>) found";

    /** 符合条件的内容有多少条。categories 不能是空的 */
    @Select("<script>SELECT COUNT(*)" + TITLE_MATCHES + "</script>")
    long countByTitle(@Param("categories") Collection<Category> categories, @Param("pattern") String pattern,
            @Param("filter") ContentFilter filter);

    /**
     * 符合条件的内容各在哪个栏目、是第几号，新发布的在前（后台还没发布过的没有发布时间，排在最后）。
     * categories 不能是空的
     */
    @Select("<script>SELECT category_id, content_id" + TITLE_MATCHES
            + " ORDER BY publish_at IS NULL, publish_at DESC, content_id DESC LIMIT #{offset}, #{limit}</script>")
    List<ContentRef> findByTitle(@Param("categories") Collection<Category> categories,
            @Param("pattern") String pattern, @Param("filter") ContentFilter filter,
            @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 打了 q 里指定的标签中任意一个的已发布内容，限定在指定的几个栏目里。标签和 categories 都不能是空的。
     * order 是 latest、hot、random 之一。一条内容打了其中好几个标签也只出现一次。
     * 先从标签关系表里找出打了这些标签的内容（只是全部内容里的一小部分），再到各栏目的数据表里逐条核对，
     * 一个栏目查一次，合到一起再排。
     */
    @Select("<script>SELECT category_id, content_id, publish_at, views FROM ("
            + "<foreach collection='categories' item='category' separator=' UNION ALL '>"
            + "SELECT DISTINCT c.category_id, c.content_id, t.publish_at, t.views FROM `${relation}` c"
            + " JOIN `${category.tableName}` t ON t.id = c.content_id AND t.category_id = c.category_id"
            + " WHERE c.category_id = #{category.id} AND c.tag_id IN"
            + " <foreach collection='q.tagIds' item='tagId' open='(' separator=',' close=')'>#{tagId}</foreach>"
            + " AND t.status = " + Content.STATUS_PUBLISHED
            + "<if test='q.coverOnly'> AND t.cover IS NOT NULL</if>"
            + "<if test='q.recommendOnly'> AND t.is_recommend = 1</if>"
            + "<if test='q.headlineOnly'> AND t.is_headline = 1</if>"
            + "<if test='q.topOnly'> AND t.is_top = 1</if>"
            + "<if test='q.excludeCategoryId != null'>"
            + " AND NOT (c.category_id = #{q.excludeCategoryId} AND c.content_id = #{q.excludeContentId})</if>"
            + "</foreach>) found"
            + " ORDER BY <choose>"
            + "<when test=\"order == 'hot'\">views DESC, content_id DESC</when>"
            + "<when test=\"order == 'random'\">RAND()</when>"
            + "<otherwise>publish_at DESC, content_id DESC</otherwise>"
            + "</choose> LIMIT #{limit}</script>")
    List<ContentRef> findByTags(@Param("relation") String relation, @Param("q") ContentQuery q,
            @Param("categories") Collection<Category> categories, @Param("order") String order,
            @Param("limit") int limit);

    /**
     * 标签或关键词里有 q.words 中任意一个词的已发布内容，限定在指定的几个栏目里（专题页用）。
     * q.words 和 categories 都不能是空的。关键词那一列先整理成英文逗号隔开、没有空格的样子，再按整个词去比
     * （和 SpecialFolder.words 拆词的规则一致）；标签用 q.wordTagIds 到标签关系表里核对。
     * order 是 latest、hot、random 之一。一个栏目查一次，合到一起再排。
     */
    @Select("<script>SELECT category_id, content_id, publish_at, views FROM ("
            + "<foreach collection='categories' item='category' separator=' UNION ALL '>"
            + "SELECT t.category_id, t.id AS content_id, t.publish_at, t.views FROM `${category.tableName}` t"
            + " WHERE t.category_id = #{category.id} AND t.status = " + Content.STATUS_PUBLISHED
            + " AND (<foreach collection='q.words' item='word' separator=' OR '>"
            + "FIND_IN_SET(#{word}, REPLACE(REPLACE(IFNULL(t.keywords, ''), '，', ','), ' ', ''))</foreach>"
            + "<if test='!q.wordTagIds.isEmpty()'> OR EXISTS (SELECT 1 FROM `${relation}` c"
            + " WHERE c.category_id = t.category_id AND c.content_id = t.id AND c.tag_id IN"
            + " <foreach collection='q.wordTagIds' item='tagId' open='(' separator=',' close=')'>#{tagId}</foreach>)"
            + "</if>)"
            + "<if test='q.coverOnly'> AND t.cover IS NOT NULL</if>"
            + "<if test='q.recommendOnly'> AND t.is_recommend = 1</if>"
            + "<if test='q.headlineOnly'> AND t.is_headline = 1</if>"
            + "<if test='q.topOnly'> AND t.is_top = 1</if>"
            + "<if test='q.excludeCategoryId != null'>"
            + " AND NOT (t.category_id = #{q.excludeCategoryId} AND t.id = #{q.excludeContentId})</if>"
            + "</foreach>) found"
            + " ORDER BY <choose>"
            + "<when test=\"order == 'hot'\">views DESC, content_id DESC</when>"
            + "<when test=\"order == 'random'\">RAND()</when>"
            + "<otherwise>publish_at DESC, content_id DESC</otherwise>"
            + "</choose> LIMIT #{limit}</script>")
    List<ContentRef> findByWords(@Param("relation") String relation, @Param("q") ContentQuery q,
            @Param("categories") Collection<Category> categories, @Param("order") String order,
            @Param("limit") int limit);
}
