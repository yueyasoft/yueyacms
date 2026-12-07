package com.kaifa.cms.stat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kaifa.cms.content.field.SiteTables;

import jakarta.annotation.PreDestroy;

/**
 * 把访问日志、访客记录先攒在内存里，每隔几秒成批写进各站点自己的表，程序正常关闭时也写一次。
 * 这样访客打开页面时不用等写数据库，访问量再大写库的次数也不多；IP 查地区也放在写库的时候做。
 * 代价是程序突然崩溃或断电时，最多丢最近几秒的记录。
 * 攒得太多（写数据库跟不上）时，新来的先不记，免得把内存撑满。
 */
@Component
public class StatRecorder {

    private static final Logger LOGGER = LoggerFactory.getLogger(StatRecorder.class);
    private static final long FLUSH_INTERVAL_MILLIS = 5_000;
    /** 内存里最多攒多少条，超过的不记 */
    private static final int MAX_PENDING = 200_000;
    /** 一条插入语句最多带多少行 */
    private static final int BATCH_SIZE = 500;

    /** 一条还没写进数据库的记录，记着是哪个站点的 */
    private record Pending<T>(int siteId, T row) {
    }

    private final StatMapper statMapper;
    private final SiteTables siteTables;
    private final IpRegions ipRegions;
    private final Queue<Pending<StatRecords.Access>> accesses = new ConcurrentLinkedQueue<>();
    private final Queue<Pending<StatRecords.Visit>> visits = new ConcurrentLinkedQueue<>();
    private final AtomicInteger pending = new AtomicInteger();
    /** 攒满了以后只在运行记录里说一次，免得刷屏 */
    private final AtomicBoolean fullWarned = new AtomicBoolean();

    public StatRecorder(StatMapper statMapper, SiteTables siteTables, IpRegions ipRegions) {
        this.statMapper = statMapper;
        this.siteTables = siteTables;
        this.ipRegions = ipRegions;
    }

    /** 记下一次页面请求 */
    public void addAccess(int siteId, StatRecords.Access row) {
        if (reserve()) {
            accesses.add(new Pending<>(siteId, row));
        }
    }

    /** 记下一次真实访问 */
    public void addVisit(int siteId, StatRecords.Visit row) {
        if (reserve()) {
            visits.add(new Pending<>(siteId, row));
        }
    }

    private boolean reserve() {
        if (pending.incrementAndGet() > MAX_PENDING) {
            pending.decrementAndGet();
            if (fullWarned.compareAndSet(false, true)) {
                LOGGER.warn("访问记录攒了 {} 条还没写进数据库，新来的先不记", MAX_PENDING);
            }
            return false;
        }
        return true;
    }

    /** 把攒下的记录写进数据库 */
    @Scheduled(fixedDelay = FLUSH_INTERVAL_MILLIS)
    public synchronized void flush() {
        Map<Integer, List<StatRecords.Access>> accessBySite = drain(accesses);
        Map<Integer, List<StatRecords.Visit>> visitBySite = drain(visits);
        accessBySite.forEach((siteId, rows) -> {
            rows.forEach(this::fillRegion);
            write(siteId, rows, true);
        });
        visitBySite.forEach((siteId, rows) -> {
            rows.forEach(this::fillRegion);
            write(siteId, rows, false);
        });
        if (pending.get() < MAX_PENDING / 2) {
            fullWarned.set(false);
        }
    }

    @PreDestroy
    public void flushOnShutdown() {
        flush();
    }

    private <T> Map<Integer, List<T>> drain(Queue<Pending<T>> queue) {
        Map<Integer, List<T>> bySite = new LinkedHashMap<>();
        Pending<T> item;
        while ((item = queue.poll()) != null) {
            pending.decrementAndGet();
            bySite.computeIfAbsent(item.siteId(), id -> new ArrayList<>()).add(item.row());
        }
        return bySite;
    }

    private void fillRegion(StatRecords.Access row) {
        IpRegions.Region region = ipRegions.lookup(row.ip);
        row.region = region.text();
        row.isp = region.isp();
    }

    private void fillRegion(StatRecords.Visit row) {
        IpRegions.Region region = ipRegions.lookup(row.ip);
        row.country = region.country();
        row.province = region.province();
        row.city = region.city();
        row.isp = region.isp();
    }

    /** 写进站点自己的表。站点已经删掉了、表出了问题，这一批就不要了，只在运行记录里说一声 */
    @SuppressWarnings("unchecked")
    private void write(int siteId, List<?> rows, boolean access) {
        try {
            String table = access ? siteTables.accessLog(siteId) : siteTables.visit(siteId);
            for (int from = 0; from < rows.size(); from += BATCH_SIZE) {
                List<?> batch = rows.subList(from, Math.min(from + BATCH_SIZE, rows.size()));
                if (access) {
                    statMapper.insertAccess(table, (List<StatRecords.Access>) batch);
                } else {
                    statMapper.insertVisits(table, (List<StatRecords.Visit>) batch);
                }
            }
        } catch (RuntimeException e) {
            LOGGER.error("写访问记录失败，站点编号 {}，丢掉 {} 条", siteId, rows.size(), e);
        }
    }
}
