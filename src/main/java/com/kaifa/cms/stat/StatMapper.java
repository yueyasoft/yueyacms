package com.kaifa.cms.stat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 访问统计的数据库读写。每个站点有自己的访问日志表（log）、访客记录表（visit）、每日统计表（daily），
 * 表名是直接拼进语句的，必须从 SiteTables 拿；按哪一列分组（column）必须是 StatService 里写死的列名。
 * 时间范围一律是 from（含）到 to（不含）。
 */
@Mapper
public interface StatMapper {

    /** 访问日志里"这个 IP 前后不久统计脚本也报回来了"的条件，a 是访问日志 */
    String HAS_VISIT = "EXISTS (SELECT 1 FROM `${visit}` v WHERE v.ip = a.ip"
            + " AND v.created_at BETWEEN a.created_at - INTERVAL 1 MINUTE AND a.created_at + INTERVAL 30 MINUTE)";
    String RANGE = " created_at &gt;= #{from} AND created_at &lt; #{to}";

    @Insert("<script>INSERT INTO `${log}` (created_at, ip, region, isp, method, url, status, kind, spider, user_agent,"
            + " referer) VALUES <foreach collection='rows' item='r' separator=','>(#{r.createdAt}, #{r.ip}, #{r.region},"
            + " #{r.isp}, #{r.method}, #{r.url}, #{r.status}, #{r.kind}, #{r.spider}, #{r.userAgent}, #{r.referer})"
            + "</foreach></script>")
    void insertAccess(@Param("log") String log, @Param("rows") List<StatRecords.Access> rows);

    @Insert("<script>INSERT INTO `${visit}` (created_at, visitor_id, new_visitor, ip, country, province, city, isp, url,"
            + " title, referer, source, source_name, device, browser, os, screen) VALUES"
            + " <foreach collection='rows' item='r' separator=','>(#{r.createdAt}, #{r.visitorId}, #{r.newVisitor},"
            + " #{r.ip}, #{r.country}, #{r.province}, #{r.city}, #{r.isp}, #{r.url}, #{r.title}, #{r.referer},"
            + " #{r.source}, #{r.sourceName}, #{r.device}, #{r.browser}, #{r.os}, #{r.screen})</foreach></script>")
    void insertVisits(@Param("visit") String visit, @Param("rows") List<StatRecords.Visit> rows);

    /** 真实访客：浏览量、访客数、IP 数；onlyNew 为真时只算第一次来的 */
    @Select("<script>SELECT COUNT(*) AS pv, COUNT(DISTINCT visitor_id) AS uv, COUNT(DISTINCT ip) AS ip"
            + " FROM `${visit}` WHERE" + RANGE + "<if test='onlyNew'> AND new_visitor = 1</if></script>")
    StatRecords.Row visitTotal(@Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, @Param("onlyNew") boolean onlyNew);

    /**
     * 真实访客按某一列分组，次数多的在前。source 不为空时只算这种来源的；chinaOnly 为真时只算国内的。
     * label 是这一组里任意一条的页面标题，只有按受访页面（url）分组时有
     */
    @Select("<script>SELECT IFNULL(`${column}`, '') AS name,"
            + " <choose><when test='column == \"url\"'>MAX(title)</when><otherwise>NULL</otherwise></choose> AS label,"
            + " COUNT(*) AS pv,"
            + " COUNT(DISTINCT visitor_id) AS uv, COUNT(DISTINCT ip) AS ip FROM `${visit}` WHERE" + RANGE
            + "<if test='source != null'> AND source = #{source}</if>"
            + "<if test='chinaOnly'> AND country = '中国'</if>"
            + " GROUP BY name ORDER BY pv DESC LIMIT #{limit}</script>")
    List<StatRecords.Row> visitGroup(@Param("visit") String visit, @Param("column") String column,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, @Param("source") String source,
            @Param("chinaOnly") boolean chinaOnly, @Param("limit") int limit);

    /** 访问日志里某一种来访者的请求次数和 IP 数，按 groupColumn 分组（为 null 时不分组，name 是空的） */
    @Select("<script>SELECT <choose><when test='groupColumn != null'>IFNULL(`${groupColumn}`, '')</when>"
            + "<otherwise>''</otherwise></choose> AS name, COUNT(*) AS pv, COUNT(DISTINCT ip) AS ip"
            + " FROM `${log}` WHERE" + RANGE + " AND kind = #{kind}"
            + "<if test='groupColumn != null'> GROUP BY name ORDER BY pv DESC LIMIT #{limit}</if></script>")
    List<StatRecords.Row> accessGroup(@Param("log") String log, @Param("kind") String kind,
            @Param("groupColumn") String groupColumn, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, @Param("limit") int limit);

    /** 看着像浏览器、统计脚本却没有报回来的请求（疑似爬虫）：次数和 IP 数 */
    @Select("<script>SELECT '' AS name, COUNT(*) AS pv, COUNT(DISTINCT a.ip) AS ip FROM `${log}` a"
            + " WHERE a.created_at &gt;= #{from} AND a.created_at &lt; #{to} AND a.kind = 'other' AND NOT "
            + HAS_VISIT + "</script>")
    StatRecords.Row suspect(@Param("log") String log, @Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /** 访问日志里全部的请求：次数和 IP 数 */
    @Select("<script>SELECT '' AS name, COUNT(*) AS pv, COUNT(DISTINCT ip) AS ip FROM `${log}` WHERE"
            + RANGE + "</script>")
    StatRecords.Row accessTotal(@Param("log") String log, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /** 访问日志、访客记录里最早的一条是什么时候；都没有记录时返回现在 */
    @Select("SELECT LEAST(IFNULL((SELECT MIN(created_at) FROM `${log}`), NOW()),"
            + " IFNULL((SELECT MIN(created_at) FROM `${visit}`), NOW()))")
    LocalDateTime earliest(@Param("log") String log, @Param("visit") String visit);

    /** 每日统计里最后算到哪一天；一天都没算过返回 null */
    @Select("SELECT MAX(stat_date) FROM `${daily}`")
    LocalDate lastSummarized(@Param("daily") String daily);

    /** 记下某一天算好的统计（同一天算过的照新的盖掉） */
    @Insert("<script>INSERT INTO `${daily}` (stat_date, item, name, pv, uv, ip) VALUES"
            + " <foreach collection='rows' item='r' separator=','>(#{date}, #{r.item}, #{r.name}, #{r.pv}, #{r.uv},"
            + " #{r.ip})</foreach> ON DUPLICATE KEY UPDATE pv = VALUES(pv), uv = VALUES(uv), ip = VALUES(ip)"
            + "</script>")
    void saveDaily(@Param("daily") String daily, @Param("date") LocalDate date,
            @Param("rows") List<StatRecords.Row> rows);

    /** 每日统计里某几项在一段日子里的数（from 含，to 不含） */
    @Select("<script>SELECT stat_date AS date, item, name, pv, uv, ip FROM `${daily}`"
            + " WHERE stat_date &gt;= #{from} AND stat_date &lt; #{to} AND item IN"
            + " <foreach collection='items' item='item' open='(' separator=',' close=')'>#{item}</foreach>"
            + " ORDER BY stat_date</script>")
    List<StatRecords.Row> daily(@Param("daily") String daily, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("items") List<String> items);

    /** 删掉某个时间以前的记录，一次最多删 limit 条（一次删太多会锁表太久），返回删了几条 */
    @Delete("DELETE FROM `${table}` WHERE created_at < #{before} LIMIT #{limit}")
    int deleteBefore(@Param("table") String table, @Param("before") LocalDateTime before, @Param("limit") int limit);

    /** 访问日志的筛选条件。filter 的 kind：visitor 真人、suspect 疑似爬虫，或者 UserAgents 里的那三种 */
    String LOG_FILTER = "<where> a.created_at &gt;= #{from} AND a.created_at &lt; #{to}"
            + "<if test='kind == \"visitor\"'> AND a.kind = 'other' AND " + HAS_VISIT + "</if>"
            + "<if test='kind == \"suspect\"'> AND a.kind = 'other' AND NOT " + HAS_VISIT + "</if>"
            + "<if test='kind == \"spider\" or kind == \"bot\"'> AND a.kind = #{kind}</if>"
            + "<if test='ip != null'> AND a.ip = #{ip}</if>"
            + "<if test='url != null'> AND a.url LIKE #{url}</if>"
            + "</where>";

    @Select("<script>SELECT COUNT(*) FROM `${log}` a" + LOG_FILTER + "</script>")
    long countLog(@Param("log") String log, @Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, @Param("kind") String kind, @Param("ip") String ip,
            @Param("url") String url);

    @Select("<script>SELECT a.id, a.created_at, a.ip, a.region, a.isp, a.method, a.url, a.status, a.kind, a.spider,"
            + " a.user_agent, a.referer, (a.kind = 'other' AND " + HAS_VISIT + ") AS visitor FROM `${log}` a"
            + LOG_FILTER + " ORDER BY a.id DESC LIMIT #{offset}, #{limit}</script>")
    List<StatRecords.Access> findLog(@Param("log") String log, @Param("visit") String visit,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, @Param("kind") String kind,
            @Param("ip") String ip, @Param("url") String url, @Param("offset") int offset,
            @Param("limit") int limit);
}
