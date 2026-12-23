package com.kaifa.cms.content.item;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 各栏目数据表里内容的读写。每个方法的第一个参数 table 是栏目的数据表。
 * 下级栏目和上级共用一个表，所以每条语句都要说明是哪个栏目（categoryId 或者 categoryIds）：
 * 表里的 category_id 记着每条内容属于哪个栏目，读写只碰属于它的那些。大栏目的列表页要连下级栏目一起列，
 * 就用几个栏目编号（categoryIds）。
 * 表名和栏目字段的名字是直接拼进语句的，必须来自栏目和字段的定义（保存定义时已经检查过只含小写字母、数字、下划线）。
 * 填的值不拼进语句，照常由数据库驱动安全地传进去。
 */
@Mapper
public interface ContentMapper {

    /**
     * 每个栏目都有的那些字段，列表和单条都取它们。副标题存在 short_title 这个字段里。
     * 表里还有 seo_title、summary、redirect_url 三个字段，是以前的「单独的网页标题」「摘要」「跳转网址」，
     * 现在不用了，留着是为了不删老数据。
     */
    String BASE_COLUMNS = "id, category_id, title, short_title AS subtitle, keywords, folder, description, cover, author,"
            + " source, source_url, status, is_top AS top, is_recommend AS recommend, is_headline AS headline,"
            + " sort, publish_at, views, updated_at";
    /** 只碰这几个栏目的内容 */
    String IN_CATEGORIES = " category_id IN <foreach collection='categoryIds' item='cid' open='(' separator=','"
            + " close=')'>#{cid}</foreach>";
    /** 只碰这一个栏目的内容 */
    String IN_CATEGORY = " category_id = #{categoryId}";
    /** 前台只看已发布的内容，这是它们共用的条件 */
    String PUBLISHED = " WHERE" + IN_CATEGORIES + " AND status = " + Content.STATUS_PUBLISHED;

    /**
     * 关键词那一列整理成"英文逗号隔开、没有空格"的样子，好用 FIND_IN_SET 按整个词去比
     * （和 SpecialFolder.words 拆词的规则一致：中文逗号当英文逗号，空格去掉）
     */
    String KEYWORD_SET = "REPLACE(REPLACE(IFNULL(keywords, ''), '，', ','), ' ', '')";

    /** 后台列表的搜索和筛选条件：标题或副标题里的字、状态，哪项没填就不管哪项 */
    String FILTER = "<where>" + IN_CATEGORIES
            + "<if test='filter.keywordPattern != null'> AND (title LIKE #{filter.keywordPattern}"
            + " OR short_title LIKE #{filter.keywordPattern})</if>"
            + "<if test='filter.status != null'> AND status = #{filter.status}</if>"
            + "<if test='filter.status == null'> AND status != " + Content.STATUS_DELETED + "</if>"
            + "</where>";

    /** 后台列表用：符合条件的内容一共多少条 */
    @Select("<script>SELECT COUNT(*) FROM `${table}`" + FILTER + "</script>")
    long count(@Param("table") String table, @Param("categoryIds") Collection<Integer> categoryIds,
            @Param("filter") ContentFilter filter);

    /** 后台列表上面的状态页签用：这几个栏目的内容按状态各有多少条，没有内容的状态不在结果里 */
    @Select("<script>SELECT status, COUNT(*) AS total FROM `${table}` WHERE" + IN_CATEGORIES
            + " GROUP BY status</script>")
    List<StatusCount> countEachStatus(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds);

    /** 表里全部内容的数量（包括回收站） */
    @Select("SELECT COUNT(*) FROM `${table}`")
    long countAll(@Param("table") String table);

    /** 表里某个状态的内容数量 */
    @Select("SELECT COUNT(*) FROM `${table}` WHERE status = #{status}")
    long countByStatus(@Param("table") String table, @Param("status") int status);

    /** 今天创建的内容数量 */
    @Select("SELECT COUNT(*) FROM `${table}` WHERE DATE(created_at) = CURDATE()")
    long countTodayCreated(@Param("table") String table);

    /** 后台列表用：没选状态时回收站以外的都列出来，只要符合条件的 */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}`" + FILTER
            + " ORDER BY is_top DESC, sort, id DESC LIMIT #{offset}, #{limit}</script>")
    List<Content> findPage(@Param("table") String table, @Param("categoryIds") Collection<Integer> categoryIds,
            @Param("filter") ContentFilter filter, @Param("offset") int offset, @Param("limit") int limit);

    /** 取一条内容的基本信息，没有返回 null */
    @Select("SELECT " + BASE_COLUMNS + " FROM `${table}` WHERE id = #{id} AND" + IN_CATEGORY)
    Content findById(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 取一条内容在栏目自己那些字段里的值，结果是"字段名 → 值"。columns 不能是空的 */
    @Select("<script>SELECT <foreach collection='columns' item='column' separator=','>`${column}`</foreach>"
            + " FROM `${table}` WHERE id = #{id} AND" + IN_CATEGORY + "</script>")
    Map<String, Object> findFields(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("id") long id, @Param("columns") List<String> columns);

    /**
     * 取一批内容在栏目自己那些字段里的值，每条一行，行里除了各字段还有 id（内容编号）。
     * ids、columns 都不能是空的。
     */
    @Select("<script>SELECT id<foreach collection='columns' item='column'>, `${column}`</foreach>"
            + " FROM `${table}` WHERE" + IN_CATEGORIES + " AND id IN"
            + " <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> findFieldsByIds(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("ids") Collection<Long> ids,
            @Param("columns") List<String> columns);

    @Select("<script>SELECT COUNT(*) FROM `${table}`" + PUBLISHED + "</script>")
    long countPublished(@Param("table") String table, @Param("categoryIds") Collection<Integer> categoryIds);

    /** 前台列表用：只要已发布的 */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}`" + PUBLISHED
            + " ORDER BY is_top DESC, sort, publish_at DESC, id DESC LIMIT #{offset}, #{limit}</script>")
    List<Content> findPublishedPage(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("offset") int offset,
            @Param("limit") int limit);

    /** 按编号取一批已发布的内容，顺序不保证。ids 不能是空的 */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}`" + PUBLISHED + " AND id IN"
            + " <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Content> findPublishedByIds(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("ids") Collection<Long> ids);

    /** 按编号取一批内容，不管什么状态，顺序不保证。ids 不能是空的 */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}` WHERE" + IN_CATEGORIES + " AND id IN"
            + " <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Content> findByIds(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("ids") Collection<Long> ids);

    /** 生成静态页面用：已发布内容的编号，从小到大，只要比 afterId 大的，一次最多 limit 个 */
    @Select("<script>SELECT id FROM `${table}`" + PUBLISHED
            + " AND id > #{afterId} ORDER BY id LIMIT #{limit}</script>")
    List<Long> findPublishedIdsAfter(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("afterId") long afterId,
            @Param("limit") int limit);

    /** 生成网站地图用：已发布内容的编号和发布时间，从小到大，只要比 afterId 大的，一次最多 limit 个 */
    @Select("<script>SELECT id AS content_id, publish_at, folder FROM `${table}`" + PUBLISHED
            + " AND id > #{afterId} ORDER BY id LIMIT #{limit}</script>")
    List<ContentRef> findPublishedRefsAfter(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("afterId") long afterId,
            @Param("limit") int limit);

    /** 上一篇：本栏目已发布的内容里，编号比它小的当中最大的那条；没有返回 null */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}`" + PUBLISHED
            + " AND id &lt; #{id} ORDER BY id DESC LIMIT 1</script>")
    Content findPreviousPublished(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("id") long id);

    /** 下一篇：本栏目已发布的内容里，编号比它大的当中最小的那条；没有返回 null */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}`" + PUBLISHED
            + " AND id > #{id} ORDER BY id LIMIT 1</script>")
    Content findNextPublished(@Param("table") String table,
            @Param("categoryIds") Collection<Integer> categoryIds, @Param("id") long id);

    /** 新增一条内容，一律先是草稿。columns 和 values 是栏目自己的字段和它们的值，一一对应 */
    @Insert("<script>INSERT INTO `${table}` (category_id, title, short_title, keywords, folder, description, cover,"
            + " author, source, source_url, is_recommend, is_headline, publish_at, status, is_top, sort,"
            + " created_by"
            + "<foreach collection='columns' item='column'>, `${column}`</foreach>"
            + ") VALUES (#{categoryId}, #{content.title}, #{content.subtitle}, #{content.keywords},"
            + " #{content.folder}, #{content.description}, #{content.cover}, #{content.author}, #{content.source},"
            + " #{content.sourceUrl}, #{content.recommend}, #{content.headline},"
            + " #{content.publishAt}, "
            + Content.STATUS_DRAFT + ", #{content.top}, #{content.sort}, #{content.createdBy}"
            + "<foreach collection='values' item='value'>, #{value}</foreach>"
            + ")</script>")
    @Options(useGeneratedKeys = true, keyProperty = "content.id", keyColumn = "id")
    void insert(@Param("table") String table, @Param("categoryId") int categoryId, @Param("content") Content content,
            @Param("columns") List<String> columns, @Param("values") List<Object> values);

    /**
     * 修改一条内容，不改状态。fields 的每一项是一个栏目字段的名字（key）和新的值（value）。
     * 置顶、推荐、头条、排序只在列表里改，发布时间第一次发布时自动记下，这里都不动；更新时间由数据库自动改成现在
     */
    @Update("<script>UPDATE `${table}` SET title = #{content.title}, short_title = #{content.subtitle},"
            + " keywords = #{content.keywords}, folder = #{content.folder},"
            + " description = #{content.description},"
            + " cover = #{content.cover}, author = #{content.author}, source = #{content.source},"
            + " source_url = #{content.sourceUrl}"
            + "<foreach collection='fields' index='column' item='value'>, `${column}` = #{value}</foreach>"
            + " WHERE id = #{content.id} AND" + IN_CATEGORY + "</script>")
    int update(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("content") Content content, @Param("fields") Map<String, Object> fields);

    /** 这个栏目里用了这个目录名的其他内容有几条（回收站里的也算），excludeId 是要排除的内容编号 */
    @Select("SELECT COUNT(*) FROM `${table}` WHERE" + IN_CATEGORY + " AND folder = #{folder} AND id <> #{excludeId}")
    int countFolder(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("folder") String folder, @Param("excludeId") long excludeId);

    /**
     * 这个栏目里关键词含有 words 中任意一个词（整个词相同才算）的已发布内容的编号。words 不能是空的。
     * 调用栏目里的内容变了以后，用它找出要重新生成的专题页
     */
    @Select("<script>SELECT id FROM `${table}` WHERE" + IN_CATEGORY + " AND status = " + Content.STATUS_PUBLISHED
            + " AND (<foreach collection='words' item='word' separator=' OR '>FIND_IN_SET(#{word}, " + KEYWORD_SET
            + ")</foreach>) ORDER BY id</script>")
    List<Long> findPublishedIdsByKeywords(@Param("table") String table, @Param("categoryId") int categoryId,
            @Param("words") Collection<String> words);

    /** 发布。发布时间只在第一次发布时记下，以后重新发布不变。回收站里的不能直接发布，要先恢复 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_PUBLISHED
            + ", publish_at = COALESCE(publish_at, NOW()) WHERE id = #{id} AND" + IN_CATEGORY
            + " AND status <> " + Content.STATUS_DELETED)
    int publish(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 提交审核：变成待审核。已经发布了的不动（要撤下来重新审核用 backToReview） */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_PENDING
            + " WHERE id = #{id} AND" + IN_CATEGORY
            + " AND status <> " + Content.STATUS_PUBLISHED
            + " AND status <> " + Content.STATUS_DELETED)
    int submitForReview(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 已经上线的内容被要审核的人改过：撤下来，变回待审核 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_PENDING
            + " WHERE id = #{id} AND" + IN_CATEGORY + " AND status = " + Content.STATUS_PUBLISHED)
    int backToReview(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 审核通过：待审核的变成已发布。发布时间和直接发布一样，只在第一次发布时记下 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_PUBLISHED
            + ", publish_at = COALESCE(publish_at, NOW()) WHERE id = #{id} AND" + IN_CATEGORY
            + " AND status = " + Content.STATUS_PENDING)
    int approve(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 退回：待审核的变回草稿 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_DRAFT
            + " WHERE id = #{id} AND" + IN_CATEGORY + " AND status = " + Content.STATUS_PENDING)
    int reject(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 下线。只有已发布的内容才能下线 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_OFFLINE
            + " WHERE id = #{id} AND" + IN_CATEGORY + " AND status = " + Content.STATUS_PUBLISHED)
    int offline(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 打上或去掉一个记号（置顶、推荐、头条）。column 是记号在表里的字段，必须来自 ContentMark */
    @Update("UPDATE `${table}` SET `${column}` = #{on} WHERE id = #{id} AND" + IN_CATEGORY)
    int updateMark(@Param("table") String table, @Param("categoryId") int categoryId, @Param("column") String column,
            @Param("id") long id, @Param("on") boolean on);

    /** 浏览量加上 added。修改时间保持不变：有人看不算内容被改过 */
    @Update("UPDATE `${table}` SET views = views + #{added}, updated_at = updated_at WHERE id = #{id}"
            + " AND" + IN_CATEGORY)
    void addViews(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id,
            @Param("added") long added);

    /** 内容换到同一个表里的另一个栏目（大栏目和下级栏目之间移动）：只改它属于哪个栏目 */
    @Update("UPDATE `${table}` SET category_id = #{toCategoryId} WHERE id = #{id} AND"
            + " category_id = #{fromCategoryId}")
    int setCategory(@Param("table") String table, @Param("id") long id, @Param("fromCategoryId") int fromCategoryId,
            @Param("toCategoryId") int toCategoryId);

    /** 真删一行（移动内容时从原栏目里删掉用） */
    @Delete("DELETE FROM `${table}` WHERE id = #{id} AND" + IN_CATEGORY)
    int delete(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 回收站里的内容，最近放进去的在前（放进回收站时修改时间会更新） */
    @Select("<script>SELECT " + BASE_COLUMNS + " FROM `${table}` WHERE" + IN_CATEGORIES
            + " AND status = " + Content.STATUS_DELETED + " ORDER BY updated_at DESC, id DESC</script>")
    List<Content> findDeleted(@Param("table") String table, @Param("categoryIds") Collection<Integer> categoryIds);

    /** 放进回收站 */
    @Update("UPDATE `${table}` SET status = " + Content.STATUS_DELETED
            + " WHERE id = #{id} AND" + IN_CATEGORY + " AND status <> " + Content.STATUS_DELETED)
    int moveToRecycleBin(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 从回收站恢复成 status（已发布或待审核）。恢复成已发布时，发布时间和发布一样只在第一次记下 */
    @Update("UPDATE `${table}` SET status = #{status}, publish_at = CASE WHEN #{status} = "
            + Content.STATUS_PUBLISHED + " THEN COALESCE(publish_at, NOW()) ELSE publish_at END"
            + " WHERE id = #{id} AND" + IN_CATEGORY + " AND status = " + Content.STATUS_DELETED)
    int restore(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id,
            @Param("status") int status);

    /** 彻底删除：只删回收站里的 */
    @Delete("DELETE FROM `${table}` WHERE id = #{id} AND" + IN_CATEGORY
            + " AND status = " + Content.STATUS_DELETED)
    int purge(@Param("table") String table, @Param("categoryId") int categoryId, @Param("id") long id);

    /** 把一条内容原样抄进另一个栏目的表（编号另起）。columns 是两张表都有的列，不含 id 和 category_id */
    @Insert("<script>INSERT INTO `${to}` (<foreach collection='columns' item='column' separator=','>`${column}`</foreach>)"
            + " SELECT <foreach collection='columns' item='column' separator=','>`${column}`</foreach>"
            + " FROM `${from}` WHERE id = #{id} AND" + IN_CATEGORY + "</script>")
    int copyRow(@Param("from") String from, @Param("to") String to, @Param("categoryId") int categoryId,
            @Param("columns") List<String> columns, @Param("id") long id);

    /** 刚插进去的那一行的编号（同一个事务里，紧跟着插入之后调用） */
    @Select("SELECT LAST_INSERT_ID()")
    long lastInsertId();
}
