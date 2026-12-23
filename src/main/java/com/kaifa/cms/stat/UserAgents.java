package com.kaifa.cms.stat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 看浏览器或程序的身份标识（User-Agent）认出它是谁：哪家搜索引擎的蜘蛛、自己说明是程序的爬虫，
 * 还是浏览器（再认出是电脑还是手机、什么浏览器、什么系统）。
 * 只看身份标识里写的字，别人冒充也认不出来；冒充的蜘蛛要反查 IP 才能分辨，这里不做。
 */
public final class UserAgents {

    /** 访问日志里的三种来访者 */
    public static final String SPIDER = "spider";
    public static final String BOT = "bot";
    public static final String OTHER = "other";

    /** 搜索引擎的蜘蛛：身份标识里有这几个字（不分大小写）→ 叫什么。按顺序认，前面的先认 */
    private static final Map<String, String> SPIDERS = spiders();
    /** 自己说明是程序的：带这些字的都算（不分大小写） */
    private static final List<String> BOT_WORDS = List.of("bot", "spider", "crawl", "slurp", "curl", "wget",
            "python", "java/", "go-http-client", "okhttp", "scrapy", "httpclient", "libwww", "headless", "phantomjs",
            "axios", "node-fetch", "postman");

    private UserAgents() {
    }

    private static Map<String, String> spiders() {
        Map<String, String> spiders = new LinkedHashMap<>();
        spiders.put("baiduspider", "百度");
        spiders.put("googlebot", "谷歌");
        spiders.put("google-inspectiontool", "谷歌");
        spiders.put("bingbot", "必应");
        spiders.put("360spider", "360");
        spiders.put("haosouspider", "360");
        spiders.put("sogou", "搜狗");
        spiders.put("bytespider", "头条");
        spiders.put("yisouspider", "神马");
        spiders.put("petalbot", "华为花瓣");
        spiders.put("yandex", "Yandex");
        spiders.put("duckduckbot", "DuckDuckGo");
        spiders.put("applebot", "苹果");
        spiders.put("slurp", "雅虎");
        spiders.put("gptbot", "OpenAI");
        spiders.put("claudebot", "Anthropic");
        spiders.put("ccbot", "CommonCrawl");
        return spiders;
    }

    /** 认得出的搜索引擎蜘蛛都叫什么，一家一个名字，按上面的顺序 */
    public static List<String> spiderNames() {
        return SPIDERS.values().stream().distinct().toList();
    }

    /** 是哪家搜索引擎的蜘蛛；不是蜘蛛返回 null */
    public static String spider(String userAgent) {
        String text = lower(userAgent);
        for (Map.Entry<String, String> spider : SPIDERS.entrySet()) {
            if (text.contains(spider.getKey())) {
                return spider.getValue();
            }
        }
        return null;
    }

    /** 访问日志里算哪一种：蜘蛛、自己说明是程序的（没有身份标识的也算）、看着像浏览器 */
    public static String kind(String userAgent) {
        if (spider(userAgent) != null) {
            return SPIDER;
        }
        String text = lower(userAgent);
        if (text.isBlank() || !text.contains("mozilla") || BOT_WORDS.stream().anyMatch(text::contains)) {
            return BOT;
        }
        return OTHER;
    }

    /** 电脑、手机还是平板 */
    public static String device(String userAgent) {
        String text = lower(userAgent);
        if (text.contains("ipad") || text.contains("tablet")
                || text.contains("android") && !text.contains("mobile")) {
            return "平板";
        }
        if (text.contains("mobile") || text.contains("iphone") || text.contains("android")
                || text.contains("harmonyos")) {
            return "手机";
        }
        return "电脑";
    }

    /** 什么浏览器。手机里常见的几个 App 内置浏览器单独认出来；按顺序认，前面的先认 */
    public static String browser(String userAgent) {
        String text = lower(userAgent);
        String[][] browsers = {
            { "micromessenger", "微信" }, { " qq/", "QQ" }, { "dingtalk", "钉钉" }, { "baiduboxapp", "百度App" },
            { "qqbrowser", "QQ浏览器" }, { "ucbrowser", "UC浏览器" }, { "quark", "夸克" }, { "2345explorer", "2345浏览器" },
            { "metasr", "搜狗浏览器" }, { "360se", "360浏览器" }, { "360ee", "360浏览器" }, { "huaweibrowser", "华为浏览器" },
            { "miuibrowser", "小米浏览器" }, { "vivobrowser", "vivo浏览器" }, { "heytapbrowser", "OPPO浏览器" },
            { "edg/", "Edge" }, { "opr/", "Opera" }, { "firefox", "Firefox" }, { "chrome", "Chrome" },
            { "safari", "Safari" }, { "trident", "IE" }, { "msie", "IE" } };
        for (String[] browser : browsers) {
            if (text.contains(browser[0])) {
                return browser[1];
            }
        }
        return "其他";
    }

    /** 什么操作系统 */
    public static String os(String userAgent) {
        String text = lower(userAgent);
        if (text.contains("harmonyos") || text.contains("openharmony")) {
            return "鸿蒙";
        }
        if (text.contains("iphone") || text.contains("ipad") || text.contains("ipod")) {
            return "iOS";
        }
        if (text.contains("android")) {
            return "Android";
        }
        if (text.contains("windows")) {
            return "Windows";
        }
        if (text.contains("mac os x") || text.contains("macintosh")) {
            return "macOS";
        }
        if (text.contains("linux")) {
            return "Linux";
        }
        return "其他";
    }

    private static String lower(String userAgent) {
        return userAgent == null ? "" : userAgent.toLowerCase(Locale.ROOT);
    }
}
