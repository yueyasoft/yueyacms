package com.kaifa.cms.stat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.kaifa.cms.common.StringUtils;

/**
 * 访问统计里用到的几种数据，都是简单的一行，字段直接写成公开的，数据库读写直接用。
 */
public final class StatRecords {

    private StatRecords() {
    }

    /** 太长的截到 max 个字，空的变成 null。访客交上来的东西长短不由我们定，写库前都过一遍 */
    public static String cut(String text, int max) {
        return StringUtils.cut(text, max);
    }

    /** 访问日志的一行：服务器收到的一次页面请求 */
    public static class Access {
        public Long id;
        public LocalDateTime createdAt;
        public String ip;
        public String region;
        public String isp;
        public String method;
        public String url;
        public int status;
        /** UserAgents.SPIDER、BOT、OTHER */
        public String kind;
        public String spider;
        public String userAgent;
        public String referer;
        /** 只在列表里用：看着像浏览器、前后不久同一个 IP 的统计脚本也报回来了，就是真人 */
        public boolean visitor;

        /** 以下给页面模板用（模板只认 getXxx） */
        public String getTime() {
            return createdAt == null ? "" : createdAt.format(TIME);
        }

        public String getIp() {
            return ip;
        }

        public String getRegion() {
            return region;
        }

        public String getIsp() {
            return isp;
        }

        public String getMethod() {
            return method;
        }

        public String getUrl() {
            return url;
        }

        public int getStatus() {
            return status;
        }

        public String getKind() {
            return kind;
        }

        public String getSpider() {
            return spider;
        }

        public String getUserAgent() {
            return userAgent;
        }

        public String getReferer() {
            return referer;
        }

        public boolean isVisitor() {
            return visitor;
        }
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 访客记录的一行：页面上的统计脚本报回来的一次真实访问 */
    public static class Visit {
        public LocalDateTime createdAt;
        public String visitorId;
        public boolean newVisitor;
        public String ip;
        public String country;
        public String province;
        public String city;
        public String isp;
        public String url;
        public String title;
        public String referer;
        public String source;
        public String sourceName;
        public String device;
        public String browser;
        public String os;
        public String screen;
    }

    /**
     * 统计出来的一行：某一项（item）里的某一个（name）有多少次（pv）、多少访客（uv）、多少个 IP（ip）。
     * label 是给人看的另一个说法（受访页面的标题），可以没有；date 只有按天的统计才有
     */
    public static class Row {
        public LocalDate date;
        public String item;
        public String name;
        public String label;
        public long pv;
        public long uv;
        public long ip;

        public Row() {
        }

        public Row(String item, String name, long pv, long uv, long ip) {
            this.item = item;
            this.name = name;
            this.pv = pv;
            this.uv = uv;
            this.ip = ip;
        }

        /** 给页面模板用 */
        public String getName() {
            return name;
        }

        public String getLabel() {
            return label;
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
    }
}
