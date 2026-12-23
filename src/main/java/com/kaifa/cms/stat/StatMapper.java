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

    /** 访问日志里"这个 IP 前后不久统计脚本也报回来了"的条件（是真人），a 是访问日志 */
    String HAS_VISIT = "EXISTS (SELECT 1 FROM `${visit}` v WHERE v.ip = a.ip"
            + " AND v.created_at BETWEEN a.created_at - INTERVAL 1 MINUTE AND a.created_at + INTERVAL 30 MINUTE)";
    String RANGE = " created_at &gt;= #{from} AND created_at &lt; #{to}";

    @Insert("<script>INSERT INTO `${log}` (created_at, ip, region, isp, method, url, status, kind, spider, user_agent,"
            + " referer) VALUES <foreach collection='rows' item='r' separator=','>(#{r.createdAt}, #{r.ip}, #{r.region},"
            + " #{r.isp}, #{r.method}, #{r.url}, #{r.status}, #{r.kind}, #{r.spider}, #{r.userAgent}, #{r.referer})"
            + "</foreach></script>")
    void insertAccess(@Param("log") String log, @Param("rows") List<StatRecords.Access> rows);

    @Insert("<script>INSERT INTO `${visit}` (created_at, visitor_id, new_visitor, ip, country, province, city, isp, url,"
            + " title, referer, source, source_name, device, browser, os, screen, user_agent) VALUES"
            + " <foreach collection='rows' item='r' separator=','>(#{r.createdAt}, #{r.visitorId}, #{r.newVisitor},"
            + " #{r.ip}, #{r.country}, #{r.province}, #{r.city}, #{r.isp}, #{r.url}, #{r.title}, #{r.referer},"
            + " #{r.source}, #{r.sourceName}, #{r.device}, #{r.browser}, #{r.os}, #{r.screen},"
            + " #{r.userAgent})</foreach></script>")
    void insertVisits(@Param("visit") String visit, @Param("rows") List<StatRecords.Visit> rows);

    /** 真实访客的几个总数，扫一遍全算出来（只读"时间、访客、IP、是不是第一次来"那个索引）：浏览量、访客数、IP 数、新访客数 */
    @Select("SELECT COUNT(*) AS pv, COUNT(DISTINCT visitor_id) AS uv, COUNT(DISTINCT ip) AS ip,"
            + " COUNT(DISTINCT CASE WHEN new_visitor = 1 THEN visitor_id END) AS new_uv"
            + " FROM `${visit}` WHERE created_at >= #{from} AND created_at < #{to}")
    StatRecords.DayTotal visitDay(@Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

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

    /** 各家搜索引擎蜘蛛的抓取次数（name 是哪一家），只读"哪家蜘蛛 + 时间"那个索引。没来过的不在里面 */
    @Select("<script>SELECT spider AS name, COUNT(*) AS pv FROM `${log}` WHERE spider IN"
            + " <foreach collection='spiders' item='s' open='(' separator=',' close=')'>#{s}</foreach> AND"
            + RANGE + " GROUP BY spider</script>")
    List<StatRecords.Row> spiderCounts(@Param("log") String log, @Param("spiders") List<String> spiders,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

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
    @Insert("<script>INSERT INTO `${daily}` (stat_date, item, name, label, pv, uv, ip) VALUES"
            + " <foreach collection='rows' item='r' separator=','>(#{date}, #{r.item}, #{r.name}, #{r.label}, #{r.pv},"
            + " #{r.uv}, #{r.ip})</foreach> ON DUPLICATE KEY UPDATE label = VALUES(label), pv = VALUES(pv),"
            + " uv = VALUES(uv), ip = VALUES(ip)</script>")
    void saveDaily(@Param("daily") String daily, @Param("date") LocalDate date,
            @Param("rows") List<StatRecords.Row> rows);

    /** 每日统计里某一项的某一个（不分组的项 name 是空字符串）在一段日子里每天的数（from 含，to 不含） */
    @Select("SELECT stat_date AS date, pv, uv, ip FROM `${daily}` WHERE item = #{item} AND name = #{name}"
            + " AND stat_date >= #{from} AND stat_date < #{to} ORDER BY stat_date")
    List<StatRecords.Row> dailySeries(@Param("daily") String daily, @Param("item") String item,
            @Param("name") String name, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 每日统计里某一项在一段日子里（from 含，to 不含）各个 name 的数，每天的加在一起，次数多的在前。
     * 访客数、IP 数是每天的相加
     */
    @Select("SELECT name, MAX(label) AS label, SUM(pv) AS pv, SUM(uv) AS uv, SUM(ip) AS ip FROM `${daily}`"
            + " WHERE item = #{item} AND stat_date >= #{from} AND stat_date < #{to}"
            + " GROUP BY name ORDER BY pv DESC LIMIT #{limit}")
    List<StatRecords.Row> dailySum(@Param("daily") String daily, @Param("item") String item,
            @Param("from") LocalDate from, @Param("to") LocalDate to, @Param("limit") int limit);

    /** 真实访客按钟点分组（name 是几点，0 到 23）：浏览量、访客数、IP 数。没人来的钟点不在里面 */
    @Select("SELECT HOUR(created_at) AS name, COUNT(*) AS pv, COUNT(DISTINCT visitor_id) AS uv,"
            + " COUNT(DISTINCT ip) AS ip FROM `${visit}` WHERE created_at >= #{from} AND created_at < #{to}"
            + " GROUP BY HOUR(created_at)")
    List<StatRecords.Row> visitHours(@Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /** 这段时间来的 IP 里，以前（from 之前、访客记录里还留着的日子）没来过的有几个 */
    @Select("SELECT COUNT(*) FROM (SELECT DISTINCT ip FROM `${visit}` WHERE created_at >= #{from}"
            + " AND created_at < #{to}) v"
            + " WHERE NOT EXISTS (SELECT 1 FROM `${visit}` o WHERE o.ip = v.ip AND o.created_at < #{from})")
    long newIps(@Param("visit") String visit, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** 每日统计里从 from 那天起，算过了（有总数那一行）却没有 item 这一项的日子 */
    @Select("SELECT t.stat_date FROM `${daily}` t WHERE t.item = 'total' AND t.stat_date >= #{from}"
            + " AND NOT EXISTS (SELECT 1 FROM `${daily}` d WHERE d.stat_date = t.stat_date AND d.item = #{item})"
            + " ORDER BY t.stat_date")
    List<LocalDate> daysWithout(@Param("daily") String daily, @Param("item") String item,
            @Param("from") LocalDate from);

    /** 从 from 起的访客记录有多少条 */
    @Select("SELECT COUNT(*) FROM `${visit}` WHERE created_at >= #{from}")
    long countVisits(@Param("visit") String visit, @Param("from") LocalDateTime from);

    /** 访客记录的一页，新的在前 */
    @Select("SELECT created_at, new_visitor, ip, country, province, city, isp, url, title, referer, source,"
            + " source_name, device, browser, os, screen, user_agent FROM `${visit}`"
            + " ORDER BY id DESC LIMIT #{offset}, #{limit}")
    List<StatRecords.Visit> findVisits(@Param("visit") String visit, @Param("offset") int offset,
            @Param("limit") int limit);

    /** 删掉某个时间以前的记录，一次最多删 limit 条（一次删太多会锁表太久），返回删了几条 */
    @Delete("DELETE FROM `${table}` WHERE created_at < #{before} LIMIT #{limit}")
    int deleteBefore(@Param("table") String table, @Param("before") LocalDateTime before, @Param("limit") int limit);

    /**
     * 爬虫日志的筛选条件。kind 是 UserAgents.SPIDER（spider 是哪一家）、UserAgents.BOT，
     * 或者 suspect 疑似爬虫（像浏览器，统计脚本却没有报回来）
     */
    String LOG_FILTER = "<where> a.created_at &gt;= #{from} AND a.created_at &lt; #{to}"
            + "<if test='kind == \"spider\"'> AND a.spider = #{spider}</if>"
            + "<if test='kind == \"bot\"'> AND a.kind = 'bot'</if>"
            + "<if test='kind == \"suspect\"'> AND a.kind = 'other' AND NOT " + HAS_VISIT + "</if>"
            + "</where>";

    @Select("<script>SELECT COUNT(*) FROM `${log}` a" + LOG_FILTER + "</script>")
    long countLog(@Param("log") String log, @Param("visit") String visit, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, @Param("kind") String kind, @Param("spider") String spider);

    /** 一页日志，新的在前。先顺着索引只挑出这一页的编号，再取这 20 行，翻到很后面也不用把前面的行都读出来 */
    @Select("<script>SELECT r.id, r.created_at, r.ip, r.region, r.isp, r.method, r.url, r.status, r.kind, r.spider,"
            + " r.user_agent, r.referer FROM (SELECT a.id FROM `${log}` a" + LOG_FILTER
            + " ORDER BY a.created_at DESC, a.id DESC LIMIT #{offset}, #{limit}) p"
            + " JOIN `${log}` r ON r.id = p.id ORDER BY r.created_at DESC, r.id DESC</script>")
    List<StatRecords.Access> findLog(@Param("log") String log, @Param("visit") String visit,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, @Param("kind") String kind,
            @Param("spider") String spider, @Param("offset") int offset, @Param("limit") int limit);
}
