package com.kaifa.cms.system.site;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * 站点的域名、文件夹名、是否启用，记在内存里。访客每来一次都要用域名找站点，这里不查数据库。
 * 站点有任何改动（新增、修改、删除、换默认站点）时 SiteService 会调 clear，下一次用到时重新从数据库读一遍。
 */
@Component
public class SiteCache {

    /** 一个站点在内存里记着的几样东西。prefix 是它的静态文件夹、模板文件夹的名字 */
    public record Entry(int id, String prefix, boolean enabled) {
    }

    private record Snapshot(Map<String, Entry> byDomain, Map<Integer, Entry> byId, Entry defaultSite) {
    }

    private final SiteMapper siteMapper;
    /** 每清一次加 1。读数据库期间被清过的话，读到的那份不留下 */
    private long version;
    private volatile Snapshot snapshot;

    public SiteCache(SiteMapper siteMapper) {
        this.siteMapper = siteMapper;
    }

    /** 这个域名或 IP 打开的是哪个站点：填过它的站点；没有站点填过就是默认站点；连默认站点都没有返回 null */
    public Entry byDomain(String domain) {
        Snapshot current = current();
        Entry entry = current.byDomain().get(domain);
        return entry != null ? entry : current.defaultSite();
    }

    /** 按编号取站点；没有返回 null */
    public Entry byId(int siteId) {
        return current().byId().get(siteId);
    }

    /** 默认站点；没有返回 null */
    public Entry defaultSite() {
        return current().defaultSite();
    }

    /** 站点有改动了，内存里这份作废 */
    public synchronized void clear() {
        version++;
        snapshot = null;
    }

    private Snapshot current() {
        Snapshot current = snapshot;
        if (current != null) {
            return current;
        }
        long startedAt;
        synchronized (this) {
            startedAt = version;
        }
        Snapshot loaded = load();
        synchronized (this) {
            if (version == startedAt) {
                snapshot = loaded;
            }
        }
        return loaded;
    }

    private Snapshot load() {
        List<Site> sites = siteMapper.findBrief();
        Map<String, Entry> byDomain = new HashMap<>();
        Map<Integer, Entry> byId = new HashMap<>();
        Entry defaultSite = null;
        for (Site site : sites) {
            Entry entry = new Entry(site.getId(), site.getPrefix(), site.isEnabled());
            byId.put(entry.id(), entry);
            if (site.getDomain() != null) {
                byDomain.put(site.getDomain(), entry);
            }
            if (site.isDefaultSite()) {
                defaultSite = entry;
            }
        }
        return new Snapshot(Map.copyOf(byDomain), Map.copyOf(byId), defaultSite);
    }
}
