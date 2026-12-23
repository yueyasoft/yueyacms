package com.kaifa.cms.stat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.content.field.SiteTables;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 访问统计：每天凌晨把前一天的各项统计算好存进每日统计表，清理过期的访问日志和访客记录。
 * 后台看统计时，汇总过的日子一律读每日统计表（原始记录删掉以后也还在），不去扫原始记录；
 * 今天和还没汇总的日子（刚过零点时的昨天）每日统计表里没有，直接用原始记录算。
 * 看好几天的数是每天的相加：浏览量、抓取次数是准的，访客数、IP 数同一个人两天都来算两次。
 */
@Service
public class StatService {

    private static final Logger LOGGER = LoggerFactory.getLogger(StatService.class);
    /** 每项统计最多列多少行 */
    private static final int TOP = 100;
    /** 一次删多少条过期记录 */
    private static final int DELETE_BATCH = 5000;

    /** 各项统计的代号，也是每日统计表里 item 那一列的值 */
    public static final String TOTAL = "total";
    public static final String NEW_VISITOR = "new";
    public static final String NEW_IP = "new_ip";
    public static final String REQUEST = "request";
    public static final String SPIDER = "spider";
    public static final String BOT = "bot";
    public static final String SUSPECT = "suspect";
    public static final String SOURCE = "source";
    public static final String ENGINE = "engine";
    public static final String SITE = "site";
    public static final String PAGE = "page";
    public static final String COUNTRY = "country";
    public static final String PROVINCE = "province";
    public static final String CITY = "city";
    public static final String DEVICE = "device";
    public static final String BROWSER = "browser";
    public static final String OS = "os";
    public static final String SPIDER_PAGE = "spider_page";
    public static final String HOUR = "hour";

    /** 真实访客按访客记录的某一列分组的那几项：项的代号 → 怎么分组 */
    private static final Map<String, Grouping> GROUPINGS = groupings();

    /** 按哪一列分组；source 不为空时只算这种来源的；chinaOnly 为真时只算国内的 */
    private record Grouping(String column, String source, boolean chinaOnly) {
    }

    private static Map<String, Grouping> groupings() {
        Map<String, Grouping> groupings = new LinkedHashMap<>();
        groupings.put(SOURCE, new Grouping("source", null, false));
        groupings.put(ENGINE, new Grouping("source_name", VisitSources.SEARCH, false));
        groupings.put(SITE, new Grouping("source_name", VisitSources.EXTERNAL, false));
        groupings.put(PAGE, new Grouping("url", null, false));
        groupings.put(COUNTRY, new Grouping("country", null, false));
        groupings.put(PROVINCE, new Grouping("province", null, true));
        groupings.put(CITY, new Grouping("city", null, true));
        groupings.put(DEVICE, new Grouping("device", null, false));
        groupings.put(BROWSER, new Grouping("browser", null, false));
        groupings.put(OS, new Grouping("os", null, false));
        return groupings;
    }

    private final StatMapper statMapper;
    private final SiteTables siteTables;
    private final SiteService siteService;
    private final TableSchema schema;
    private final StatRecorder recorder;
    /** 访问日志、访客记录留多少天 */
    private final int keepDays;

    public StatService(StatMapper statMapper, SiteTables siteTables, SiteService siteService, TableSchema schema,
            StatRecorder recorder, @Value("${cms.stat.keep-days}") int keepDays) {
        this.statMapper = statMapper;
        this.siteTables = siteTables;
        this.siteService = siteService;
        this.schema = schema;
        this.recorder = recorder;
        if (keepDays < 1) {
            throw new IllegalArgumentException("配置文件里的 cms.stat.keep-days 要填 1 或者更大的数字，现在是 " + keepDays);
        }
        this.keepDays = keepDays;
    }

    /** 一段时间：from（含）到 to（不含） */
    public record Range(LocalDateTime from, LocalDateTime to) {

        /** 从 days 天前的零点到明天零点；days 为 1 就是今天 */
        public static Range lastDays(int days) {
            LocalDate tomorrow = LocalDate.now().plusDays(1);
            return new Range(tomorrow.minusDays(days).atStartOfDay(), tomorrow.atStartOfDay());
        }

        public static Range day(LocalDate date) {
            return new Range(date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        }
    }

    /** 走势图上的一天：日期（例如 2026-12-05）和这一天的浏览量（爬虫是抓取次数）、访客数、IP 数 */
    public record DayPoint(String day, long pv, long uv, long ip) {
    }

    /**
     * 真实访客走势图上的一天：浏览量、访客数、IP 数，新 IP（以前没来过的 IP）、老 IP，新用户（第一次来的访客）、老用户
     */
    public record VisitorDay(String day, long pv, long uv, long ip, long newIp, long oldIp, long newUv,
            long oldUv) {
    }

    /** 真实访客某一个钟点（例如 08:00）的浏览量、访客数、IP 数 */
    public record HourPoint(String hour, long pv, long uv, long ip) {
    }

    /** 真实访客的几个总数：浏览量、访客数、IP 数、新访客数 */
    public record Totals(long pv, long uv, long ip, long newUv) {
    }

    /**
     * 一种爬虫。kind 是 UserAgents.SPIDER（spider 是哪一家搜索引擎）、UserAgents.BOT 自己说明是程序的，
     * 或者 SUSPECT 疑似爬虫（像浏览器，统计脚本却没有报回来）；后两种的 spider 是 null
     */
    public record Crawler(String kind, String spider) {

        /** 页面上它的代号：蜘蛛是哪一家，别的是 kind */
        public String code() {
            return spider == null ? kind : spider;
        }

        /** 每日统计表里它是这一项里的哪一个：蜘蛛是哪一家，别的不分 */
        String name() {
            return spider == null ? "" : spider;
        }
    }

    /**
     * 一段时间里的各项统计：项的代号 → 这一项的各行（次数多的在前），直接用原始记录算。每天凌晨汇总时用。
     * 只有一行、不分组的项（总数、新访客、新 IP、全部请求、自称程序的、疑似爬虫）那一行的 name 是空的
     */
    private Map<String, List<StatRecords.Row>> report(int siteId, Range range) {
        // 刚攒下还没写进库的也算上
        recorder.flush();
        String visit = siteTables.visit(siteId);
        String log = siteTables.accessLog(siteId);
        LocalDateTime from = range.from();
        LocalDateTime to = range.to();
        StatRecords.DayTotal total = statMapper.visitDay(visit, from, to);
        Map<String, List<StatRecords.Row>> report = new LinkedHashMap<>();
        report.put(TOTAL, List.of(new StatRecords.Row(null, "", total.pv, total.uv, total.ip)));
        report.put(NEW_VISITOR, List.of(new StatRecords.Row(null, "", 0, total.newUv, 0)));
        report.put(NEW_IP, List.of(newIps(visit, range)));
        report.put(HOUR, statMapper.visitHours(visit, from, to));
        report.put(REQUEST, List.of(statMapper.accessTotal(log, from, to)));
        report.put(SPIDER, statMapper.accessGroup(log, UserAgents.SPIDER, "spider", from, to, TOP));
        report.put(BOT, statMapper.accessGroup(log, UserAgents.BOT, null, from, to, TOP));
        report.put(SUSPECT, List.of(statMapper.suspect(log, visit, from, to)));
        report.put(SPIDER_PAGE, statMapper.accessGroup(log, UserAgents.SPIDER, "url", from, to, TOP));
        GROUPINGS.forEach((item, by) -> report.put(item,
                statMapper.visitGroup(visit, by.column(), from, to, by.source(), by.chinaOnly(), TOP)));
        return report;
    }

    /** 一段时间里真实访客的几个总数，直接用原始记录算（后台首页看今天的） */
    public Totals visitorTotals(int siteId, Range range) {
        recorder.flush();
        StatRecords.DayTotal total = statMapper.visitDay(siteTables.visit(siteId), range.from(), range.to());
        return new Totals(total.pv, total.uv, total.ip, total.newUv);
    }

    /** 这段时间里以前没来过的 IP 有几个，写成统计的一行（数在 ip 里） */
    private StatRecords.Row newIps(String visit, Range range) {
        return new StatRecords.Row(null, "", 0, 0, statMapper.newIps(visit, range.from(), range.to()));
    }

    /** 还没汇总的日子里真实访客某一项的各行，直接用原始记录算 */
    private List<StatRecords.Row> live(int siteId, String item, Range range) {
        String visit = siteTables.visit(siteId);
        if (TOTAL.equals(item)) {
            StatRecords.DayTotal total = statMapper.visitDay(visit, range.from(), range.to());
            return List.of(new StatRecords.Row(null, "", total.pv, total.uv, total.ip));
        }
        if (HOUR.equals(item)) {
            return statMapper.visitHours(visit, range.from(), range.to());
        }
        Grouping by = GROUPINGS.get(item);
        if (by == null) {
            throw new IllegalArgumentException("真实访客没有这一项统计：" + item);
        }
        return statMapper.visitGroup(visit, by.column(), range.from(), range.to(), by.source(), by.chinaOnly(), TOP);
    }

    /**
     * 一段日子（整天整天的）里真实访客某一项的各行，次数多的在前。汇总过的日子读每日统计表，
     * 今天和还没汇总的日子直接算，两边同名的加在一起；访客数、IP 数是每天的相加
     */
    public List<StatRecords.Row> visitorRows(int siteId, Range range, String item) {
        recorder.flush();
        LocalDate from = range.from().toLocalDate();
        LocalDate to = range.to().toLocalDate();
        LocalDate liveFrom = firstUnsummarized(siteId);
        Map<String, StatRecords.Row> merged = new LinkedHashMap<>();
        if (from.isBefore(liveFrom)) {
            add(merged, statMapper.dailySum(siteTables.statDaily(siteId), item, from,
                    to.isBefore(liveFrom) ? to : liveFrom, TOP));
        }
        if (to.isAfter(liveFrom)) {
            LocalDate start = from.isBefore(liveFrom) ? liveFrom : from;
            add(merged, live(siteId, item, new Range(start.atStartOfDay(), range.to())));
        }
        List<StatRecords.Row> rows = new ArrayList<>(merged.values());
        rows.sort((a, b) -> Long.compare(b.pv, a.pv));
        return rows.size() > TOP ? rows.subList(0, TOP) : rows;
    }

    /** 把 rows 加进 merged（name → 行），同名的数相加 */
    private void add(Map<String, StatRecords.Row> merged, List<StatRecords.Row> rows) {
        for (StatRecords.Row row : rows) {
            String name = row.name == null ? "" : row.name;
            StatRecords.Row sum = merged.computeIfAbsent(name, key -> new StatRecords.Row(null, key, 0, 0, 0));
            sum.pv += row.pv;
            sum.uv += row.uv;
            sum.ip += row.ip;
            if (row.label != null) {
                sum.label = row.label;
            }
        }
    }

    /** 一段日子里真实访客的浏览量 */
    public long visitorPv(int siteId, Range range) {
        long pv = 0;
        for (StatRecords.Row row : visitorRows(siteId, range, TOTAL)) {
            pv += row.pv;
        }
        return pv;
    }

    /** 最近 days 天真实访客每天的数，按日子从早到晚。汇总过的日子读每日统计表，今天和还没汇总的日子直接算 */
    public List<VisitorDay> visitorTrend(int siteId, int days) {
        recorder.flush();
        String visit = siteTables.visit(siteId);
        LocalDate today = LocalDate.now();
        LocalDate first = today.minusDays(days - 1L);
        LocalDate liveFrom = firstUnsummarized(siteId);
        Map<LocalDate, StatRecords.Row> total = stored(siteId, TOTAL, "", first, liveFrom);
        Map<LocalDate, StatRecords.Row> fresh = stored(siteId, NEW_VISITOR, "", first, liveFrom);
        Map<LocalDate, StatRecords.Row> freshIp = stored(siteId, NEW_IP, "", first, liveFrom);
        List<VisitorDay> points = new ArrayList<>();
        for (LocalDate date = first; !date.isAfter(today); date = date.plusDays(1)) {
            long pv = 0;
            long uv = 0;
            long ip = 0;
            long newUv = 0;
            long newIp = 0;
            if (date.isBefore(liveFrom)) {
                StatRecords.Row row = total.get(date);
                if (row != null) {
                    pv = row.pv;
                    uv = row.uv;
                    ip = row.ip;
                }
                newUv = fresh.containsKey(date) ? fresh.get(date).uv : 0;
                newIp = freshIp.containsKey(date) ? freshIp.get(date).ip : 0;
            } else {
                Range day = Range.day(date);
                StatRecords.DayTotal row = statMapper.visitDay(visit, day.from(), day.to());
                pv = row.pv;
                uv = row.uv;
                ip = row.ip;
                newUv = row.newUv;
                newIp = newIps(visit, day).ip;
            }
            points.add(new VisitorDay(date.toString(), pv, uv, ip, newIp, ip - newIp, newUv, uv - newUv));
        }
        return points;
    }

    /**
     * 某一天真实访客每个钟点的数，从 0 点起按钟点排。过去的日子 24 个钟点都有（没人来的是 0）；
     * 今天只到现在这个钟点，后面的还没到，不给
     */
    public List<HourPoint> visitorHours(int siteId, LocalDate date) {
        Map<String, StatRecords.Row> byHour = new LinkedHashMap<>();
        for (StatRecords.Row row : visitorRows(siteId, Range.day(date), HOUR)) {
            byHour.put(row.name, row);
        }
        int lastHour = date.equals(LocalDate.now()) ? LocalDateTime.now().getHour() : 23;
        List<HourPoint> points = new ArrayList<>();
        for (int hour = 0; hour <= lastHour; hour++) {
            StatRecords.Row row = byHour.get(String.valueOf(hour));
            String label = String.format("%02d:00", hour);
            points.add(row == null ? new HourPoint(label, 0, 0, 0) : new HourPoint(label, row.pv, row.uv, row.ip));
        }
        return points;
    }

    /**
     * 最近 days 天某一种爬虫每天的抓取次数，按日子从早到晚。汇总过的日子读每日统计表，今天和还没汇总的日子直接数；
     * knownDay 那天的次数调用的地方已经数过了（knownCount），不再数一遍
     */
    public List<DayPoint> crawlerTrend(int siteId, int days, Crawler crawler, LocalDate knownDay, long knownCount) {
        recorder.flush();
        String log = siteTables.accessLog(siteId);
        String visit = siteTables.visit(siteId);
        LocalDate today = LocalDate.now();
        LocalDate first = today.minusDays(days - 1L);
        LocalDate liveFrom = firstUnsummarized(siteId);
        Map<LocalDate, StatRecords.Row> stored = stored(siteId, crawler.kind(), crawler.name(), first, liveFrom);
        List<DayPoint> points = new ArrayList<>();
        for (LocalDate date = first; !date.isAfter(today); date = date.plusDays(1)) {
            long count;
            if (date.equals(knownDay)) {
                count = knownCount;
            } else if (date.isBefore(liveFrom)) {
                count = stored.containsKey(date) ? stored.get(date).pv : 0;
            } else {
                Range day = Range.day(date);
                count = statMapper.countLog(log, visit, day.from(), day.to(), crawler.kind(), crawler.spider());
            }
            points.add(new DayPoint(date.toString(), count, 0, 0));
        }
        return points;
    }

    /** 每日统计表里某一项的某一个在一段日子里（from 含，to 不含）存好的数：哪一天 → 那一行 */
    private Map<LocalDate, StatRecords.Row> stored(int siteId, String item, String name, LocalDate from,
            LocalDate to) {
        Map<LocalDate, StatRecords.Row> byDay = new LinkedHashMap<>();
        for (StatRecords.Row row : statMapper.dailySeries(siteTables.statDaily(siteId), item, name, from, to)) {
            byDay.put(row.date, row);
        }
        return byDay;
    }

    /**
     * 真实访客的访问日志，一页，新的在前。总条数不去数整张表：汇总过的日子用每日统计表里的浏览量相加，
     * 今天和还没汇总的日子直接数
     */
    public PageResult<StatRecords.Visit> visitLog(int siteId, int page, int pageSize) {
        recorder.flush();
        String visit = siteTables.visit(siteId);
        LocalDate liveFrom = firstUnsummarized(siteId);
        long total = statMapper.countVisits(visit, liveFrom.atStartOfDay());
        for (StatRecords.Row row : statMapper.dailySum(siteTables.statDaily(siteId), TOTAL,
                LocalDate.now().minusDays(keepDays), liveFrom, TOP)) {
            total += row.pv;
        }
        int validPage = PageResult.clampPage(page, pageSize, total);
        return new PageResult<>(statMapper.findVisits(visit, PageResult.offset(validPage, pageSize), pageSize),
                validPage, pageSize, total);
    }

    /**
     * 某一天各种爬虫的抓取次数：爬虫的代号（Crawler.code()）→ 次数，这一天没来过的蜘蛛不在里面。
     * 汇总过的日子读每日统计表，今天和还没汇总的日子直接数
     */
    public Map<String, Long> crawlerCounts(int siteId, LocalDate date) {
        recorder.flush();
        Map<String, Long> counts = new LinkedHashMap<>();
        if (date.isBefore(firstUnsummarized(siteId))) {
            String daily = siteTables.statDaily(siteId);
            for (String item : List.of(SPIDER, BOT, SUSPECT)) {
                for (StatRecords.Row row : statMapper.dailySum(daily, item, date, date.plusDays(1), TOP)) {
                    counts.put(SPIDER.equals(item) ? row.name : item, row.pv);
                }
            }
            return counts;
        }
        String log = siteTables.accessLog(siteId);
        String visit = siteTables.visit(siteId);
        Range day = Range.day(date);
        for (StatRecords.Row row : statMapper.spiderCounts(log, UserAgents.spiderNames(), day.from(), day.to())) {
            counts.put(row.name, row.pv);
        }
        for (String kind : List.of(BOT, SUSPECT)) {
            counts.put(kind, statMapper.countLog(log, visit, day.from(), day.to(), kind, null));
        }
        return counts;
    }

    /** 某一天某一种爬虫的日志，一页，新的在前。total 是它这一天一共多少条（crawlerCounts 里数过的） */
    public PageResult<StatRecords.Access> crawlerLog(int siteId, LocalDate date, Crawler crawler, int page,
            int pageSize, long total) {
        recorder.flush();
        Range range = Range.day(date);
        int validPage = PageResult.clampPage(page, pageSize, total);
        List<StatRecords.Access> rows = statMapper.findLog(siteTables.accessLog(siteId), siteTables.visit(siteId),
                range.from(), range.to(), crawler.kind(), crawler.spider(), PageResult.offset(validPage, pageSize),
                pageSize);
        return new PageResult<>(rows, validPage, pageSize, total);
    }

    /** 程序启动好以后：已有的站点补上统计用的表（老站点没有），再把没算的日子补算上、清理过期的记录 */
    @EventListener(ApplicationReadyEvent.class)
    public void onStart() {
        for (Site site : siteService.listBrief()) {
            if (site.getDomain() != null) {
                schema.createSiteTables(site.getPrefix());
            }
        }
        Thread worker = new Thread(this::daily, "stat-daily");
        worker.setDaemon(true);
        worker.start();
    }

    /** 每天凌晨：每个站点把昨天（还有以前漏算的日子）算好存起来，再删掉过期的访问日志和访客记录 */
    @Scheduled(cron = "0 5 0 * * *")
    public void daily() {
        recorder.flush();
        for (Site site : siteService.listBrief()) {
            if (site.getDomain() == null) {
                continue;
            }
            try {
                summarize(site.getId());
                cleanUp(site.getId());
            } catch (RuntimeException e) {
                LOGGER.error("访问统计的每日汇总出错，站点 {}", site.getDomain(), e);
            }
        }
    }

    /**
     * 每日统计表里还没汇总的第一天：上次算到的第二天，一次都没算过就是最早一条记录那天。
     * 原始记录只留 keepDays 天，再早的算不了
     */
    private LocalDate firstUnsummarized(int siteId) {
        LocalDate last = statMapper.lastSummarized(siteTables.statDaily(siteId));
        LocalDate start = last != null ? last.plusDays(1)
                : statMapper.earliest(siteTables.accessLog(siteId), siteTables.visit(siteId)).toLocalDate();
        LocalDate oldestKept = LocalDate.now().minusDays(keepDays);
        return start.isBefore(oldestKept) ? oldestKept : start;
    }

    /**
     * 从还没汇总的第一天算到昨天。
     * 以前算过的日子里还没有"新 IP""钟点"这两项的（这两项是后来加的），访客记录还留着的先补算上
     */
    private void summarize(int siteId) {
        String daily = siteTables.statDaily(siteId);
        String visit = siteTables.visit(siteId);
        LocalDate oldestKept = LocalDate.now().minusDays(keepDays);
        for (LocalDate date : statMapper.daysWithout(daily, NEW_IP, oldestKept)) {
            save(daily, date, Map.of(NEW_IP, List.of(newIps(visit, Range.day(date)))));
        }
        for (LocalDate date : statMapper.daysWithout(daily, HOUR, oldestKept)) {
            Range day = Range.day(date);
            save(daily, date, Map.of(HOUR, statMapper.visitHours(visit, day.from(), day.to())));
        }
        for (LocalDate date = firstUnsummarized(siteId); date.isBefore(LocalDate.now()); date = date.plusDays(1)) {
            save(daily, date, report(siteId, Range.day(date)));
        }
    }

    /** 把某一天算好的各项统计存进每日统计表 */
    private void save(String daily, LocalDate date, Map<String, List<StatRecords.Row>> report) {
        List<StatRecords.Row> rows = new ArrayList<>();
        for (Map.Entry<String, List<StatRecords.Row>> item : report.entrySet()) {
            for (StatRecords.Row row : item.getValue()) {
                // 全是 0 的不存；总数、新 IP 那一行总是存，用来记下"这一天这一项算过了"
                boolean empty = row.pv == 0 && row.uv == 0 && row.ip == 0;
                if (!empty || TOTAL.equals(item.getKey()) || NEW_IP.equals(item.getKey())) {
                    String name = StatRecords.cut(row.name, 255);
                    StatRecords.Row saved = new StatRecords.Row(item.getKey(), name == null ? "" : name, row.pv,
                            row.uv, row.ip);
                    saved.label = StatRecords.cut(row.label, 200);
                    rows.add(saved);
                }
            }
        }
        if (!rows.isEmpty()) {
            statMapper.saveDaily(daily, date, dedupe(rows));
        }
    }

    /** 截短以后可能有两行同名的（很长的网址），合成一行，免得存的时候撞上 */
    private List<StatRecords.Row> dedupe(List<StatRecords.Row> rows) {
        Map<String, StatRecords.Row> merged = new LinkedHashMap<>();
        for (StatRecords.Row row : rows) {
            merged.merge(row.item + "\n" + row.name, row, (a, b) -> {
                StatRecords.Row sum = new StatRecords.Row(a.item, a.name, a.pv + b.pv, a.uv + b.uv, a.ip + b.ip);
                sum.label = a.label;
                return sum;
            });
        }
        return new ArrayList<>(merged.values());
    }

    private void cleanUp(int siteId) {
        LocalDateTime before = LocalDate.now().minusDays(keepDays).atStartOfDay();
        for (String table : List.of(siteTables.accessLog(siteId), siteTables.visit(siteId))) {
            while (statMapper.deleteBefore(table, before, DELETE_BATCH) == DELETE_BATCH) {
                // 一批一批删，直到删完
            }
        }
    }

    /** 访问日志、访客记录留多少天 */
    public int getKeepDays() {
        return keepDays;
    }
}
