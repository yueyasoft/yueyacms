package com.kaifa.cms.content.view;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentMapper;

import jakarta.annotation.PreDestroy;

/**
 * 浏览量计数。有人打开内容页时不马上写数据库，先在内存里给这条内容的数字加 1，
 * 每隔一会儿把攒下的数成批写回栏目自己的数据表，程序正常关闭时也写一次。
 * 这样访问量再大，写数据库的次数也不多。代价是程序突然崩溃或断电时，最多丢最近这一小段时间攒下的数。
 * 每打开一次就算一次，不按访客去重，同一个访客反复刷新也每次都加。
 */
@Service
public class ViewCounter {

    private static final Logger LOGGER = LoggerFactory.getLogger(ViewCounter.class);
    /** 每隔多久把攒下的浏览量写回数据库 */
    private static final long FLUSH_INTERVAL_MILLIS = 30_000;

    private final ContentMapper contentMapper;
    /** 正在被人看的内容：栏目编号:内容编号 → 它的计数 */
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public ViewCounter(ContentMapper contentMapper) {
        this.contentMapper = contentMapper;
    }

    /**
     * 有人看了一条内容，浏览量加 1。
     * 返回这条内容现在的浏览量；内容不存在或者没发布返回 -1。
     */
    public long hit(Category category, long contentId) {
        String key = category.getId() + ":" + contentId;
        long[] total = { -1 };
        counters.compute(key, (k, existing) -> {
            Counter counter = existing != null ? existing : load(category, contentId);
            if (counter == null) {
                return null;
            }
            // 栏目改了英文代号的话表名会变，每次都用最新的
            counter.table = category.getTableName();
            counter.active = true;
            counter.pending++;
            total[0] = counter.saved + counter.pending;
            return counter;
        });
        return total[0];
    }

    /** 把攒下的浏览量写回数据库，并清理这段时间没人看的内容 */
    @Scheduled(fixedDelay = FLUSH_INTERVAL_MILLIS)
    @PreDestroy
    public void flush() {
        for (String key : counters.keySet()) {
            counters.computeIfPresent(key, (k, counter) -> {
                long added = counter.pending;
                if (added > 0 && !write(counter, added)) {
                    return null;
                }
                counter.saved += added;
                counter.pending = 0;
                boolean keep = counter.active;
                counter.active = false;
                return keep ? counter : null;
            });
        }
    }

    /** 第一次有人看这条内容时，从数据库里读出它已有的浏览量；内容不存在或者没发布返回 null */
    private Counter load(Category category, long contentId) {
        Content content = contentMapper.findById(category.getTableName(), category.getId(), contentId);
        if (content == null || !content.isPublished()) {
            return null;
        }
        Counter counter = new Counter();
        counter.categoryId = category.getId();
        counter.contentId = contentId;
        counter.saved = content.getViews();
        return counter;
    }

    /** 写不进去（比如内容或栏目刚被删掉）就放弃这一笔，在程序的运行记录里留一行 */
    private boolean write(Counter counter, long added) {
        try {
            contentMapper.addViews(counter.table, counter.categoryId, counter.contentId, added);
            return true;
        } catch (RuntimeException e) {
            LOGGER.warn("浏览量写入失败：栏目 {} 内容 {}", counter.categoryId, counter.contentId, e);
            return false;
        }
    }

    /** 一条内容的计数。只在 counters 的 compute 里读写，同一时刻只有一个线程在动它 */
    private static final class Counter {
        private int categoryId;
        private long contentId;
        private String table;
        /** 数据库里已经记下的浏览量 */
        private long saved;
        /** 攒着还没写回数据库的 */
        private long pending;
        /** 上次写回以后有没有人看过；一直没人看的就从内存里拿掉 */
        private boolean active;
    }
}
