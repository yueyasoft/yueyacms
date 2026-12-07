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
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.content.field.SiteTables;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteService;

/**
 * 访问统计：按一段时间算各项统计，每天凌晨把前一天的算好存进每日统计表，清理过期的访问日志和访客记录。
 * 算一段时间（今天、昨天、最近 7 天、最近 30 天）时直接用原始记录算，访客数、IP 数是这段时间里去重的；
 * 每日统计表只存每天算好的数，原始记录删掉以后也还在，走势图用它。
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

    /** 走势图上的一天。不用 record：页面模板会把 record 的 pv() 当成方法，取不到数 */
    public static final class DayPoint {

        private final LocalDate date;
        private final long pv;
        private final long uv;
        private final long ip;
        private final long spider;
        private final long suspect;

        DayPoint(LocalDate date, long pv, long uv, long ip, long spider, long suspect) {
            this.date = date;
            this.pv = pv;
            this.uv = uv;
            this.ip = ip;
            this.spider = spider;
            this.suspect = suspect;
        }

        public String getLabel() {
            return date.getMonthValue() + "-" + date.getDayOfMonth();
        }

        /** 日期写成文字，例如 2026-12-05 */
        public String getDay() {
            return date.toString();
        }

        public long getPv() {
            return pv;
        }

        public long getUv() {
            return uv;
        }

        public long getIp() {
            return ip;
        }

        public long getSpider() {
            return spider;
        }

        public long getSuspect() {
            return suspect;
        }
    }

    /**
     * 一段时间里的各项统计：项的代号 → 这一项的各行（次数多的在前）。
     * 只有一行、不分组的项（总数、新访客、全部请求、自称程序的、疑似爬虫）那一行的 name 是空的
     */
    public Map<String, List<StatRecords.Row>> report(int siteId, Range range) {
        // 刚攒下还没写进库的也算上
        recorder.flush();
        String visit = siteTables.visit(siteId);
        String log = siteTables.accessLog(siteId);
        LocalDateTime from = range.from();
        LocalDateTime to = range.to();
        Map<String, List<StatRecords.Row>> report = new LinkedHashMap<>();
        report.put(TOTAL, List.of(statMapper.visitTotal(visit, from, to, false)));
        report.put(NEW_VISITOR, List.of(statMapper.visitTotal(visit, from, to, true)));
        report.put(REQUEST, List.of(statMapper.accessTotal(log, from, to)));
        report.put(SPIDER, statMapper.accessGroup(log, UserAgents.SPIDER, "spider", from, to, TOP));
        report.put(BOT, statMapper.accessGroup(log, UserAgents.BOT, null, from, to, TOP));
        report.put(SUSPECT, List.of(statMapper.suspect(log, visit, from, to)));
        report.put(SPIDER_PAGE, statMapper.accessGroup(log, UserAgents.SPIDER, "url", from, to, TOP));
        report.put(SOURCE, statMapper.visitGroup(visit, "source", from, to, null, false, TOP));
        report.put(ENGINE, statMapper.visitGroup(visit, "source_name", from, to, VisitSources.SEARCH, false, TOP));
        report.put(SITE, statMapper.visitGroup(visit, "source_name", from, to, VisitSources.EXTERNAL, false, TOP));
        report.put(PAGE, statMapper.visitGroup(visit, "url", from, to, null, false, TOP));
        report.put(COUNTRY, statMapper.visitGroup(visit, "country", from, to, null, false, TOP));
        report.put(PROVINCE, statMapper.visitGroup(visit, "province", from, to, null, true, TOP));
        report.put(CITY, statMapper.visitGroup(visit, "city", from, to, null, true, TOP));
        report.put(DEVICE, statMapper.visitGroup(visit, "device", from, to, null, false, TOP));
        report.put(BROWSER, statMapper.visitGroup(visit, "browser", from, to, null, false, TOP));
        report.put(OS, statMapper.visitGroup(visit, "os", from, to, null, false, TOP));
        return report;
    }

    /**
     * 最近 days 天每天的浏览量、访客数、IP 数、蜘蛛来访、疑似爬虫，按日子从早到晚。
     * 以前的日子用每日统计表里存好的；今天的还没存，直接算；哪天没有就是 0
     */
    public List<DayPoint> trend(int siteId, int days) {
        LocalDate today = LocalDate.now();
        LocalDate first = today.minusDays(days - 1L);
        Map<LocalDate, long[]> byDay = new LinkedHashMap<>();
        for (LocalDate date = first; !date.isAfter(today); date = date.plusDays(1)) {
            byDay.put(date, new long[5]);
        }
        for (StatRecords.Row row : statMapper.daily(siteTables.statDaily(siteId), first, today,
                List.of(TOTAL, SPIDER, SUSPECT))) {
            add(byDay.get(row.date), row.item, row);
        }
        for (Map.Entry<String, List<StatRecords.Row>> item : report(siteId, Range.day(today)).entrySet()) {
            item.getValue().forEach(row -> add(byDay.get(today), item.getKey(), row));
        }
        List<DayPoint> points = new ArrayList<>();
        byDay.forEach((date, v) -> points.add(new DayPoint(date, v[0], v[1], v[2], v[3], v[4])));
        return points;
    }

    private void add(long[] values, String item, StatRecords.Row row) {
        if (values == null) {
            return;
        }
        switch (item) {
            case TOTAL -> {
                values[0] += row.pv;
                values[1] += row.uv;
                values[2] += row.ip;
            }
            case SPIDER -> values[3] += row.pv;
            case SUSPECT -> values[4] += row.pv;
            default -> {
                // 别的项走势图不用
            }
        }
    }

    /** 访问日志的一页。kind、ip、url 是筛选条件，没填是 null；url 是网址里含有的字 */
    public PageResult<StatRecords.Access> log(int siteId, Range range, String kind, String ip, String url,
            int page, int pageSize) {
        recorder.flush();
        String log = siteTables.accessLog(siteId);
        String visit = siteTables.visit(siteId);
        String pattern = StringUtils.likePattern(url);
        long total = statMapper.countLog(log, visit, range.from(), range.to(), kind, ip, pattern);
        int validPage = PageResult.clampPage(page, pageSize, total);
        List<StatRecords.Access> rows = statMapper.findLog(log, visit, range.from(), range.to(), kind, ip, pattern,
                PageResult.offset(validPage, pageSize), pageSize);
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

    /** 从上次算到的第二天（一次都没算过就从最早一条记录那天）算到昨天 */
    private void summarize(int siteId) {
        String daily = siteTables.statDaily(siteId);
        LocalDate last = statMapper.lastSummarized(daily);
        LocalDate start = last != null ? last.plusDays(1)
                : statMapper.earliest(siteTables.accessLog(siteId), siteTables.visit(siteId)).toLocalDate();
        LocalDate oldestKept = LocalDate.now().minusDays(keepDays);
        if (start.isBefore(oldestKept)) {
            start = oldestKept;
        }
        for (LocalDate date = start; date.isBefore(LocalDate.now()); date = date.plusDays(1)) {
            List<StatRecords.Row> rows = new ArrayList<>();
            for (Map.Entry<String, List<StatRecords.Row>> item : report(siteId, Range.day(date)).entrySet()) {
                for (StatRecords.Row row : item.getValue()) {
                    // 全是 0 的不存；总数那一行总是存，用来记下"这一天算过了"
                    boolean empty = row.pv == 0 && row.uv == 0 && row.ip == 0;
                    if (!empty || TOTAL.equals(item.getKey())) {
                        String name = StatRecords.cut(row.name, 255);
                        rows.add(new StatRecords.Row(item.getKey(), name == null ? "" : name, row.pv, row.uv, row.ip));
                    }
                }
            }
            statMapper.saveDaily(daily, date, dedupe(rows));
        }
    }

    /** 截短以后可能有两行同名的（很长的网址），合成一行，免得存的时候撞上 */
    private List<StatRecords.Row> dedupe(List<StatRecords.Row> rows) {
        Map<String, StatRecords.Row> merged = new LinkedHashMap<>();
        for (StatRecords.Row row : rows) {
            merged.merge(row.item + "\n" + row.name, row, (a, b) -> new StatRecords.Row(a.item, a.name,
                    a.pv + b.pv, a.uv + b.uv, a.ip + b.ip));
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
