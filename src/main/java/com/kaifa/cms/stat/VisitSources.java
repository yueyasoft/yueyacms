package com.kaifa.cms.stat;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 访客是从哪里来的：看来路（从哪个网址点过来的）分成四种，
 * 直接打开（没有来路）、搜索引擎（认出是哪家）、别的网站（记下网站的域名）、站内（从本站别的页面点过来）。
 */
public final class VisitSources {

    public static final String DIRECT = "direct";
    public static final String SEARCH = "search";
    public static final String EXTERNAL = "external";
    public static final String INTERNAL = "internal";

    /** 页面上显示的名字 */
    public static final Map<String, String> LABELS = Map.of(DIRECT, "直接打开", SEARCH, "搜索引擎",
            EXTERNAL, "别的网站", INTERNAL, "站内跳转");

    /** 搜索引擎：来路的域名里有这几个字 → 叫什么。按顺序认，前面的先认 */
    private static final Map<String, String> ENGINES = engines();

    /** 认出来的来源：source 是上面四种之一，name 是哪家搜索引擎或者哪个网站（直接打开、站内的是 null） */
    public record Source(String source, String name) {
    }

    private VisitSources() {
    }

    private static Map<String, String> engines() {
        Map<String, String> engines = new LinkedHashMap<>();
        engines.put("baidu.com", "百度");
        engines.put("google.", "谷歌");
        engines.put("bing.com", "必应");
        engines.put("so.com", "360");
        engines.put("sogou.com", "搜狗");
        engines.put("sm.cn", "神马");
        engines.put("toutiao.com", "头条");
        engines.put("yandex.", "Yandex");
        engines.put("duckduckgo.com", "DuckDuckGo");
        engines.put("yahoo.", "雅虎");
        return engines;
    }

    /** referer 是来路，siteDomain 是本站的域名 */
    public static Source of(String referer, String siteDomain) {
        String host = host(referer);
        if (host == null) {
            return new Source(DIRECT, null);
        }
        if (host.equals(siteDomain)) {
            return new Source(INTERNAL, null);
        }
        for (Map.Entry<String, String> engine : ENGINES.entrySet()) {
            if (host.contains(engine.getKey())) {
                return new Source(SEARCH, engine.getValue());
            }
        }
        return new Source(EXTERNAL, host);
    }

    private static String host(String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            String host = URI.create(referer.trim()).getHost();
            return host == null || host.isBlank() ? null : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
