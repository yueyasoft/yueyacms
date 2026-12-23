package com.kaifa.cms.stat;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台「统计」菜单下的两页：真实访客（时段分布、趋势图、今昨对比、访问日志、来源受访页面地区设备的明细）和
 * 爬虫（各家搜索引擎蜘蛛某一天的抓取次数、选中那一种的走势和日志）。看的是当前站点的。
 * 页面打开以后，上面的数都是页面向这里的几个 data 地址要来的，切换、刷新都只是再要一次，页面不重新打开。
 */
@Controller
@RequestMapping("/admin/stat")
public class StatController {

    private static final String VISITOR_MENU = "stat";
    private static final String CRAWLER_MENU = "stat-spider";
    /** 爬虫的走势图能看最近多少天：天数（写成文字）→ 名字 */
    private static final Map<String, String> TREND_DAYS = trendDays();
    /** 真实访客的趋势图能看最近多少天：天数（写成文字）→ 名字 */
    private static final Map<String, String> VISITOR_TREND_DAYS = visitorTrendDays();
    /** 明细能选的时间范围：代号 → 名字 */
    private static final Map<String, String> RANGES = ranges();
    /** 明细的几个页签：代号 → 名字 */
    private static final Map<String, String> DETAIL_TABS = detailTabs();
    /** 搜索引擎蜘蛛以外的两种爬虫：代号 → 名字 */
    private static final Map<String, String> OTHER_CRAWLERS = otherCrawlers();
    /** 访问日志、爬虫日志一页多少条 */
    private static final int LOG_PAGE_SIZE = 20;
    private static final String UNKNOWN = "未知";

    private final StatService statService;
    private final CurrentSite currentSite;

    public StatController(StatService statService, CurrentSite currentSite) {
        this.statService = statService;
        this.currentSite = currentSite;
    }

    private static Map<String, String> trendDays() {
        Map<String, String> days = new LinkedHashMap<>();
        days.put("7", "近 7 天");
        days.put("30", "近 30 天");
        days.put("60", "近 60 天");
        days.put("90", "近 90 天");
        days.put("180", "近 180 天");
        days.put("365", "近 1 年");
        return days;
    }

    private static Map<String, String> visitorTrendDays() {
        Map<String, String> days = new LinkedHashMap<>();
        days.put("60", "60天");
        days.put("90", "90天");
        days.put("180", "180天");
        days.put("365", "365天");
        return days;
    }

    private static Map<String, String> ranges() {
        Map<String, String> ranges = new LinkedHashMap<>();
        ranges.put("today", "今天");
        ranges.put("yesterday", "昨天");
        ranges.put("7", "近 7 天");
        ranges.put("30", "近 30 天");
        return ranges;
    }

    private static Map<String, String> detailTabs() {
        Map<String, String> tabs = new LinkedHashMap<>();
        tabs.put("source", "来源");
        tabs.put("page", "受访页面");
        tabs.put("region", "地区");
        tabs.put("device", "设备");
        return tabs;
    }

    private static Map<String, String> otherCrawlers() {
        Map<String, String> crawlers = new LinkedHashMap<>();
        crawlers.put(StatService.BOT, "其他程序");
        crawlers.put(StatService.SUSPECT, "疑似爬虫");
        return crawlers;
    }

    /** 今昨对比：今天、昨天每个钟点的数 */
    public record Compare(List<StatService.HourPoint> today, List<StatService.HourPoint> yesterday) {
    }

    /** 真实访客的访问日志的一页 */
    public record VisitLog(List<VisitRow> rows, int page, int pageSize, long total) {
    }

    /** 真实访客的访问日志里的一行 */
    public record VisitRow(String time, String ip, String region, String isp, String source, String referer,
            String url, String title, String device, String browser, String os, String screen,
            String userAgent) {
    }

    /** 明细里的一块表：标题、第一列叫什么、各行、占比按什么算 */
    public record Section(String title, String nameTitle, List<Item> rows, long base) {
    }

    /** 明细表里的一行。label 是受访页面的标题，别的表没有 */
    public record Item(String name, String label, long pv, long uv, long ip) {
    }

    /** 爬虫页上的数：各种爬虫这一天的抓取次数、选中的是哪一种、它的走势、它这一天的日志 */
    public record CrawlerData(List<Card> cards, String crawler, String crawlerName,
            List<StatService.DayPoint> trend, List<LogRow> log, int page, int pageSize, long total) {
    }

    /** 一种爬虫的卡片：代号、名字、这一天的抓取次数 */
    public record Card(String code, String name, long count) {
    }

    /** 爬虫日志里的一行 */
    public record LogRow(String time, String ip, String region, String isp, String method, String url, int status,
            String userAgent, String referer) {
    }

    @GetMapping
    @RequireMenu(VISITOR_MENU)
    public String visitor(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("trendDays", VISITOR_TREND_DAYS);
        model.addAttribute("today", today.toString());
        model.addAttribute("earliest", today.minusDays(statService.getKeepDays() - 1L).toString());
        model.addAttribute("ranges", RANGES);
        model.addAttribute("tabs", DETAIL_TABS);
        return "admin/stat/visitor";
    }

    @GetMapping("/visitor/hours")
    @RequireMenu(VISITOR_MENU)
    @ResponseBody
    public List<StatService.HourPoint> visitorHours(@RequestParam String date) {
        return statService.visitorHours(currentSite.getId(), dayOf(date));
    }

    @GetMapping("/visitor/trend")
    @RequireMenu(VISITOR_MENU)
    @ResponseBody
    public List<StatService.VisitorDay> visitorTrend(@RequestParam int days) {
        if (!VISITOR_TREND_DAYS.containsKey(String.valueOf(days))) {
            throw new BusinessException("趋势图不能看最近 " + days + " 天");
        }
        return statService.visitorTrend(currentSite.getId(), days);
    }

    @GetMapping("/visitor/compare")
    @RequireMenu(VISITOR_MENU)
    @ResponseBody
    public Compare visitorCompare() {
        int siteId = currentSite.getId();
        LocalDate today = LocalDate.now();
        return new Compare(statService.visitorHours(siteId, today),
                statService.visitorHours(siteId, today.minusDays(1)));
    }

    @GetMapping("/visitor/log")
    @RequireMenu(VISITOR_MENU)
    @ResponseBody
    public VisitLog visitorLog(@RequestParam(defaultValue = "1") int page) {
        PageResult<StatRecords.Visit> log = statService.visitLog(currentSite.getId(), page, LOG_PAGE_SIZE);
        List<VisitRow> rows = new ArrayList<>();
        for (StatRecords.Visit visit : log.getItems()) {
            rows.add(new VisitRow(visit.createdAt.format(StatRecords.TIME), visit.ip, regionOf(visit), visit.isp,
                    sourceOf(visit), visit.referer, visit.url, visit.title, visit.device, visit.browser, visit.os,
                    visit.screen, visit.userAgent));
        }
        return new VisitLog(rows, log.getPage(), log.getPageSize(), log.getTotal());
    }

    @GetMapping("/visitor/detail")
    @RequireMenu(VISITOR_MENU)
    @ResponseBody
    public List<Section> visitorDetail(@RequestParam String tab, @RequestParam String range) {
        int siteId = currentSite.getId();
        StatService.Range period = rangeOf(range);
        long total = statService.visitorPv(siteId, period);
        return switch (tab) {
            case "source" -> List.of(
                    new Section("来源类型", "来源",
                            sources(statService.visitorRows(siteId, period, StatService.SOURCE)), total),
                    section("搜索引擎", "搜索引擎", siteId, period, StatService.ENGINE, total),
                    section("外部网站", "网站", siteId, period, StatService.SITE, total));
            case "page" -> List.of(section("受访页面", "页面", siteId, period, StatService.PAGE, total));
            case "region" -> List.of(
                    section("省份", "省份", siteId, period, StatService.PROVINCE, total),
                    section("城市", "城市", siteId, period, StatService.CITY, total),
                    section("国家和地区", "国家和地区", siteId, period, StatService.COUNTRY, total));
            case "device" -> List.of(
                    section("设备", "设备", siteId, period, StatService.DEVICE, total),
                    section("浏览器", "浏览器", siteId, period, StatService.BROWSER, total),
                    section("操作系统", "操作系统", siteId, period, StatService.OS, total));
            default -> throw new BusinessException("没有这个明细：" + tab);
        };
    }

    @GetMapping("/spider")
    @RequireMenu(CRAWLER_MENU)
    public String crawler(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("trendDays", TREND_DAYS);
        model.addAttribute("today", today.toString());
        model.addAttribute("earliest", today.minusDays(statService.getKeepDays() - 1L).toString());
        model.addAttribute("firstCrawler", UserAgents.spiderNames().get(0));
        return "admin/stat/crawler";
    }

    @GetMapping("/spider/data")
    @RequireMenu(CRAWLER_MENU)
    @ResponseBody
    public CrawlerData crawlerData(@RequestParam String crawler, @RequestParam String date,
            @RequestParam int days, @RequestParam(defaultValue = "1") int page) {
        int siteId = currentSite.getId();
        LocalDate day = dayOf(date);
        StatService.Crawler selected = crawlerOf(crawler);
        // 各种爬虫这一天的次数只数一遍：卡片、日志的总条数、走势图上这一天的点都用它
        Map<String, Long> counts = statService.crawlerCounts(siteId, day);
        List<Card> cards = new ArrayList<>();
        for (String name : UserAgents.spiderNames()) {
            cards.add(new Card(name, name, counts.getOrDefault(name, 0L)));
        }
        OTHER_CRAWLERS.forEach((code, name) -> cards.add(new Card(code, name, counts.getOrDefault(code, 0L))));
        long total = counts.getOrDefault(selected.code(), 0L);
        PageResult<StatRecords.Access> log = statService.crawlerLog(siteId, day, selected, page, LOG_PAGE_SIZE,
                total);
        List<LogRow> rows = new ArrayList<>();
        for (StatRecords.Access row : log.getItems()) {
            rows.add(new LogRow(row.createdAt.format(StatRecords.TIME), row.ip, row.region, row.isp, row.method,
                    row.url, row.status, row.userAgent, row.referer));
        }
        return new CrawlerData(cards, crawler, OTHER_CRAWLERS.getOrDefault(crawler, crawler),
                statService.crawlerTrend(siteId, validDays(days), selected, day, total), rows, log.getPage(),
                log.getPageSize(), log.getTotal());
    }

    /** 页面要数时传来的条件不对：告诉页面错在哪 */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public Map<String, String> invalid(BusinessException e) {
        return Map.of("message", e.getMessage());
    }

    private int validDays(int days) {
        if (!TREND_DAYS.containsKey(String.valueOf(days))) {
            throw new BusinessException("走势图不能看最近 " + days + " 天");
        }
        return days;
    }

    private StatService.Range rangeOf(String range) {
        return switch (range) {
            case "today" -> StatService.Range.lastDays(1);
            case "yesterday" -> StatService.Range.day(LocalDate.now().minusDays(1));
            case "7" -> StatService.Range.lastDays(7);
            case "30" -> StatService.Range.lastDays(30);
            default -> throw new BusinessException("没有这个时间范围：" + range);
        };
    }

    /** 页面上选的日子：只能是访问日志、访客记录还留着的那些天 */
    private LocalDate dayOf(String date) {
        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new BusinessException("日期不对：" + date);
        }
        LocalDate today = LocalDate.now();
        if (day.isAfter(today) || day.isBefore(today.minusDays(statService.getKeepDays() - 1L))) {
            throw new BusinessException("只能看最近 " + statService.getKeepDays() + " 天的");
        }
        return day;
    }

    private StatService.Crawler crawlerOf(String code) {
        if (OTHER_CRAWLERS.containsKey(code)) {
            return new StatService.Crawler(code, null);
        }
        if (UserAgents.spiderNames().contains(code)) {
            return new StatService.Crawler(UserAgents.SPIDER, code);
        }
        throw new BusinessException("没有这种爬虫：" + code);
    }

    private Section section(String title, String nameTitle, int siteId, StatService.Range period, String item,
            long total) {
        List<Item> items = new ArrayList<>();
        for (StatRecords.Row row : statService.visitorRows(siteId, period, item)) {
            items.add(new Item(row.name == null || row.name.isEmpty() ? UNKNOWN : row.name, row.label, row.pv,
                    row.uv, row.ip));
        }
        return new Section(title, nameTitle, items, total);
    }

    /** 来源类型那几行：代号换成名字 */
    private List<Item> sources(List<StatRecords.Row> rows) {
        List<Item> items = new ArrayList<>();
        for (StatRecords.Row row : rows) {
            items.add(new Item(VisitSources.LABELS.getOrDefault(row.name, UNKNOWN), null, row.pv, row.uv, row.ip));
        }
        return items;
    }

    /** 访客在哪：国内的写省和市，国外的写国家 */
    private String regionOf(StatRecords.Visit visit) {
        if (visit.province == null && visit.city == null) {
            return visit.country == null ? UNKNOWN : visit.country;
        }
        String province = visit.province == null ? "" : visit.province;
        String city = visit.city == null || visit.city.equals(visit.province) ? "" : visit.city;
        return (province + " " + city).trim();
    }

    /** 访客从哪来：搜索引擎、外部网站写出是哪一家 */
    private String sourceOf(StatRecords.Visit visit) {
        String label = VisitSources.LABELS.getOrDefault(visit.source, UNKNOWN);
        return visit.sourceName == null ? label : label + "：" + visit.sourceName;
    }
}
