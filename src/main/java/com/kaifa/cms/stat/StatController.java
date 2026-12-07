package com.kaifa.cms.stat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台「统计」菜单下的几页：概况（今天、昨天的数和最近 30 天的走势）、来源、受访页面、地区设备、
 * 蜘蛛爬虫、访问日志。看的是当前站点的。每页各有自己的菜单权限。
 */
@Controller
@RequestMapping("/admin/stat")
public class StatController {

    private static final String REPORT_VIEW = "admin/stat/report";
    private static final int TREND_DAYS = 30;
    private static final int LOG_PAGE_SIZE = 50;
    /** 能选的时间范围：代号 → 名字 */
    private static final Map<String, String> RANGES = ranges();
    private static final String DEFAULT_RANGE = "today";
    /** 访问日志能筛的来访者：代号 → 名字 */
    private static final Map<String, String> LOG_KINDS = logKinds();
    private static final Pattern IP = Pattern.compile("[0-9a-fA-F:.]{2,45}");
    private static final String UNKNOWN = "（不知道）";

    private final StatService statService;
    private final CurrentSite currentSite;

    public StatController(StatService statService, CurrentSite currentSite) {
        this.statService = statService;
        this.currentSite = currentSite;
    }

    private static Map<String, String> ranges() {
        Map<String, String> ranges = new LinkedHashMap<>();
        ranges.put("today", "今天");
        ranges.put("yesterday", "昨天");
        ranges.put("7", "最近 7 天");
        ranges.put("30", "最近 30 天");
        return ranges;
    }

    private static Map<String, String> logKinds() {
        Map<String, String> kinds = new LinkedHashMap<>();
        kinds.put("", "全部");
        kinds.put("visitor", "真实访客");
        kinds.put(UserAgents.SPIDER, "搜索引擎蜘蛛");
        kinds.put(UserAgents.BOT, "自称程序的爬虫");
        kinds.put("suspect", "疑似爬虫");
        return kinds;
    }

    /**
     * 页面上的一块统计表：标题、第一列叫什么、各行、占比按什么算（0 就不显示占比）、是不是真实访客的数（有访客数一列）。
     * 不用 record：页面模板会把 record 的 title() 当成方法，取不到值
     */
    public static final class Section {

        private final String title;
        private final String nameTitle;
        private final List<StatRecords.Row> rows;
        private final long base;
        private final boolean visits;

        Section(String title, String nameTitle, List<StatRecords.Row> rows, long base, boolean visits) {
            this.title = title;
            this.nameTitle = nameTitle;
            this.rows = rows;
            this.base = base;
            this.visits = visits;
        }

        public String getTitle() {
            return title;
        }

        public String getNameTitle() {
            return nameTitle;
        }

        public List<StatRecords.Row> getRows() {
            return rows;
        }

        public long getBase() {
            return base;
        }

        public boolean isVisits() {
            return visits;
        }
    }

    @GetMapping
    @RequireMenu("stat")
    public String overview(Model model) {
        int siteId = currentSite.getId();
        model.addAttribute("today", statService.report(siteId, StatService.Range.lastDays(1)));
        model.addAttribute("yesterday", statService.report(siteId,
                StatService.Range.day(LocalDate.now().minusDays(1))));
        model.addAttribute("trend", statService.trend(siteId, TREND_DAYS));
        model.addAttribute("keepDays", statService.getKeepDays());
        return "admin/stat/overview";
    }

    @GetMapping("/source")
    @RequireMenu("stat-source")
    public String source(@RequestParam(defaultValue = DEFAULT_RANGE) String range, Model model) {
        Map<String, List<StatRecords.Row>> report = report(range, model);
        long total = first(report, StatService.TOTAL).pv;
        List<StatRecords.Row> sources = new ArrayList<>();
        for (StatRecords.Row row : report.get(StatService.SOURCE)) {
            StatRecords.Row shown = copy(row);
            shown.name = VisitSources.LABELS.getOrDefault(row.name, UNKNOWN);
            sources.add(shown);
        }
        return sections(model, "来源", "stat-source", List.of(
                new Section("从哪里来", "来源", sources, total, true),
                new Section("搜索引擎", "搜索引擎", named(report.get(StatService.ENGINE)), total, true),
                new Section("别的网站", "网站", named(report.get(StatService.SITE)), total, true)));
    }

    @GetMapping("/page")
    @RequireMenu("stat-page")
    public String page(@RequestParam(defaultValue = DEFAULT_RANGE) String range, Model model) {
        Map<String, List<StatRecords.Row>> report = report(range, model);
        long total = first(report, StatService.TOTAL).pv;
        return sections(model, "受访页面", "stat-page", List.of(
                new Section("看的人多的页面（最多列 100 个）", "页面", report.get(StatService.PAGE), total, true)));
    }

    @GetMapping("/region")
    @RequireMenu("stat-region")
    public String region(@RequestParam(defaultValue = DEFAULT_RANGE) String range, Model model) {
        Map<String, List<StatRecords.Row>> report = report(range, model);
        long total = first(report, StatService.TOTAL).pv;
        return sections(model, "地区设备", "stat-region", List.of(
                new Section("国内省份", "省份", named(report.get(StatService.PROVINCE)), total, true),
                new Section("国内城市", "城市", named(report.get(StatService.CITY)), total, true),
                new Section("国家和地区", "国家和地区", named(report.get(StatService.COUNTRY)), total, true),
                new Section("设备", "设备", named(report.get(StatService.DEVICE)), total, true),
                new Section("浏览器", "浏览器", named(report.get(StatService.BROWSER)), total, true),
                new Section("操作系统", "操作系统", named(report.get(StatService.OS)), total, true)));
    }

    @GetMapping("/spider")
    @RequireMenu("stat-spider")
    public String spider(@RequestParam(defaultValue = DEFAULT_RANGE) String range, Model model) {
        Map<String, List<StatRecords.Row>> report = report(range, model);
        List<StatRecords.Row> spiders = report.get(StatService.SPIDER);
        long spiderTotal = spiders.stream().mapToLong(row -> row.pv).sum();
        StatRecords.Row bot = first(report, StatService.BOT);
        StatRecords.Row suspect = first(report, StatService.SUSPECT);
        List<StatRecords.Row> crawlers = List.of(
                new StatRecords.Row(null, "搜索引擎蜘蛛（合计）", spiderTotal, 0,
                        spiders.stream().mapToLong(row -> row.ip).sum()),
                new StatRecords.Row(null, "自称程序的爬虫", bot.pv, 0, bot.ip),
                new StatRecords.Row(null, "疑似爬虫（像浏览器，但不跑统计脚本）", suspect.pv, 0, suspect.ip));
        long allBots = spiderTotal + bot.pv + suspect.pv;
        return sections(model, "蜘蛛爬虫", "stat-spider", List.of(
                new Section("各家搜索引擎的蜘蛛", "蜘蛛", spiders, spiderTotal, false),
                new Section("不是真人的来访", "种类", crawlers, allBots, false),
                new Section("蜘蛛爬得多的页面（最多列 100 个）", "页面", report.get(StatService.SPIDER_PAGE),
                        spiderTotal, false)));
    }

    @GetMapping("/log")
    @RequireMenu("stat-log")
    public String log(@RequestParam(defaultValue = DEFAULT_RANGE) String range,
            @RequestParam(defaultValue = "") String kind, @RequestParam(defaultValue = "") String ip,
            @RequestParam(defaultValue = "") String url, @RequestParam(defaultValue = "1") int page, Model model) {
        String validRange = RANGES.containsKey(range) ? range : DEFAULT_RANGE;
        String validKind = LOG_KINDS.containsKey(kind) ? kind : "";
        String validIp = IP.matcher(ip.trim()).matches() ? ip.trim() : "";
        // cut 遇到没填的会返回 null，页面和下面的判断都要字符串，这里换成空字符串
        String cutUrl = StringUtils.cut(url, 100);
        String word = cutUrl == null ? "" : cutUrl;
        model.addAttribute("page", statService.log(currentSite.getId(), rangeOf(validRange),
                validKind.isEmpty() ? null : validKind, validIp.isEmpty() ? null : validIp,
                word.isEmpty() ? null : word, page, LOG_PAGE_SIZE));
        model.addAttribute("ranges", RANGES);
        model.addAttribute("range", validRange);
        model.addAttribute("kinds", LOG_KINDS);
        model.addAttribute("kind", validKind);
        model.addAttribute("ip", validIp);
        model.addAttribute("url", word);
        model.addAttribute("keepDays", statService.getKeepDays());
        return "admin/stat/log";
    }

    /** 选的时间范围的统计，顺带把范围和这段时间的总数放进页面 */
    private Map<String, List<StatRecords.Row>> report(String range, Model model) {
        String valid = RANGES.containsKey(range) ? range : DEFAULT_RANGE;
        Map<String, List<StatRecords.Row>> report = statService.report(currentSite.getId(), rangeOf(valid));
        model.addAttribute("ranges", RANGES);
        model.addAttribute("range", valid);
        model.addAttribute("total", first(report, StatService.TOTAL));
        return report;
    }

    private StatService.Range rangeOf(String range) {
        return switch (range) {
            case "yesterday" -> StatService.Range.day(LocalDate.now().minusDays(1));
            case "7" -> StatService.Range.lastDays(7);
            case "30" -> StatService.Range.lastDays(30);
            default -> StatService.Range.lastDays(1);
        };
    }

    private String sections(Model model, String title, String active, List<Section> sections) {
        model.addAttribute("title", title);
        model.addAttribute("active", active);
        // 菜单代号 stat-source 对应的地址是 /admin/stat/source，换时间范围时回到这一页
        model.addAttribute("pageUrl", "/admin/stat/" + active.substring("stat-".length()));
        model.addAttribute("sections", sections);
        return REPORT_VIEW;
    }

    private StatRecords.Row first(Map<String, List<StatRecords.Row>> report, String item) {
        List<StatRecords.Row> rows = report.get(item);
        return rows == null || rows.isEmpty() ? new StatRecords.Row(item, "", 0, 0, 0) : rows.get(0);
    }

    /** 名字是空的（查不到地区之类）写成"不知道" */
    private List<StatRecords.Row> named(List<StatRecords.Row> rows) {
        List<StatRecords.Row> named = new ArrayList<>();
        for (StatRecords.Row row : rows) {
            StatRecords.Row shown = copy(row);
            if (shown.name == null || shown.name.isEmpty()) {
                shown.name = UNKNOWN;
            }
            named.add(shown);
        }
        return named;
    }

    private StatRecords.Row copy(StatRecords.Row row) {
        StatRecords.Row copy = new StatRecords.Row(row.item, row.name, row.pv, row.uv, row.ip);
        copy.label = row.label;
        return copy;
    }
}
