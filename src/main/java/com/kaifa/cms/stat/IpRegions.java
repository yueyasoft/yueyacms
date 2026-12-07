package com.kaifa.cms.stat;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;

import org.lionsoul.ip2region.service.Config;
import org.lionsoul.ip2region.service.Ip2Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;

/**
 * 查 IP 在哪里：国家、省、市、运营商。用的是开源的 ip2region，数据文件（IPv4 和 IPv6 各一个）放在程序里，
 * 整个读进内存，在本机查，一次不到 1 毫秒，不访问外面的网站。
 * 程序启动好以后在后台把数据读进来，读好以前查到的都是空的（这几秒的访问记录只是没有地区）。
 * 要换新版本的数据，把 resources/ip2region 里的两个文件换掉重新打包。
 */
@Component
public class IpRegions {

    private static final Logger LOGGER = LoggerFactory.getLogger(IpRegions.class);
    private static final String V4_FILE = "ip2region/ip2region_v4.xdb";
    private static final String V6_FILE = "ip2region/ip2region_v6.xdb";
    /** 数据里"不知道"写成 0，内网地址写成 Reserved */
    private static final String UNKNOWN = "0";
    private static final String RESERVED = "Reserved";
    private static final String LOCAL_NETWORK = "内网";

    /** 查到的一个 IP 的地区，不知道的项是 null */
    public record Region(String country, String province, String city, String isp) {

        static final Region EMPTY = new Region(null, null, null, null);

        /** 写在访问日志里的样子：国家 省 市，重复的去掉（比如"中国 北京市 北京市"写成"中国 北京市"） */
        public String text() {
            StringBuilder text = new StringBuilder();
            for (String part : new String[] { country, province, city }) {
                if (part != null && text.indexOf(part) < 0) {
                    text.append(text.length() == 0 ? "" : " ").append(part);
                }
            }
            return text.length() == 0 ? null : text.toString();
        }
    }

    private volatile Ip2Region searcher;

    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        Thread loader = new Thread(() -> {
            try (InputStream v4 = new ClassPathResource(V4_FILE).getInputStream();
                    InputStream v6 = new ClassPathResource(V6_FILE).getInputStream()) {
                Config v4Config = Config.custom().setCachePolicy(Config.BufferCache).setXdbInputStream(v4).asV4();
                Config v6Config = Config.custom().setCachePolicy(Config.BufferCache).setXdbInputStream(v6).asV6();
                searcher = Ip2Region.create(v4Config, v6Config);
            } catch (Exception e) {
                LOGGER.error("读 IP 地区数据失败，访问统计里不会有地区", e);
            }
        }, "ip-region-loader");
        loader.setDaemon(true);
        loader.start();
    }

    /** 查一个 IP。本机、局域网的算"内网"；数据还没读好、IP 写法不对、查不到，都返回各项为空的结果 */
    public Region lookup(String ip) {
        Ip2Region current = searcher;
        if (ip == null || ip.isBlank()) {
            return Region.EMPTY;
        }
        if (isLocal(ip)) {
            return new Region(LOCAL_NETWORK, null, null, null);
        }
        if (current == null) {
            return Region.EMPTY;
        }
        try {
            return parse(current.search(ip));
        } catch (Exception e) {
            return Region.EMPTY;
        }
    }

    /** 本机（127.x、::1）、局域网（192.168.x 这些）。只认写成数字的 IP，不会去查域名 */
    private boolean isLocal(String ip) {
        if (!ip.matches("[0-9a-fA-F:.]+")) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            return address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /** 查到的是"国家|省|市|运营商|国家代码"这样一串 */
    private Region parse(String text) {
        if (text == null || text.isEmpty()) {
            return Region.EMPTY;
        }
        String[] parts = text.split("\\|", -1);
        if (parts.length > 0 && RESERVED.equals(parts[0])) {
            return new Region(LOCAL_NETWORK, null, null, null);
        }
        return new Region(part(parts, 0), part(parts, 1), part(parts, 2), part(parts, 3));
    }

    private String part(String[] parts, int index) {
        if (index >= parts.length) {
            return null;
        }
        String value = parts[index].trim();
        return value.isEmpty() || UNKNOWN.equals(value) || RESERVED.equals(value) ? null : value;
    }

    @PreDestroy
    public void close() {
        Ip2Region current = searcher;
        searcher = null;
        if (current != null) {
            try {
                current.close();
            } catch (InterruptedException e) {
                // 程序正在关，关不干净也无所谓
                Thread.currentThread().interrupt();
            }
        }
    }
}
