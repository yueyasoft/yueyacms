package com.kaifa.cms.admin.page;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.field.SiteTables;
import com.kaifa.cms.content.file.UploadFileMapper;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentMapper;
import com.kaifa.cms.content.tag.TagMapper;
import com.kaifa.cms.stat.StatRecords;
import com.kaifa.cms.stat.StatService;

/**
 * 后台首页要显示的数据：站点概览、今日统计、待审核数、系统信息。
 * 内容的数量要按栏目数据表一张一张地数（每个栏目有自己的表，下级栏目和上级共用一个表，所以表名要去重）。
 */
@Service
public class DashboardService {

    private final CategoryService categoryService;
    private final ContentMapper contentMapper;
    private final TagMapper tagMapper;
    private final UploadFileMapper fileMapper;
    private final StatService statService;
    private final SiteTables siteTables;
    private final DataSource dataSource;
    private final String staticDir;

    public DashboardService(CategoryService categoryService, ContentMapper contentMapper,
            TagMapper tagMapper, UploadFileMapper fileMapper, StatService statService, SiteTables siteTables,
            DataSource dataSource, @Value("${cms.static-dir}") String staticDir) {
        this.categoryService = categoryService;
        this.contentMapper = contentMapper;
        this.tagMapper = tagMapper;
        this.fileMapper = fileMapper;
        this.statService = statService;
        this.siteTables = siteTables;
        this.dataSource = dataSource;
        this.staticDir = staticDir;
    }

    /** 站点概览：栏目数、内容总数（按状态分）、标签数、附件数 */
    public SiteOverview siteOverview(int siteId) {
        int categoryCount = categoryService.list(siteId).size();

        long totalContent = 0;
        long publishedCount = 0;
        long draftCount = 0;
        long pendingCount = 0;
        long offlineCount = 0;
        for (String table : contentTables(siteId)) {
            totalContent += contentMapper.countAll(table);
            publishedCount += contentMapper.countByStatus(table, Content.STATUS_PUBLISHED);
            draftCount += contentMapper.countByStatus(table, Content.STATUS_DRAFT);
            pendingCount += contentMapper.countByStatus(table, Content.STATUS_PENDING);
            offlineCount += contentMapper.countByStatus(table, Content.STATUS_OFFLINE);
        }

        long tagCount = tagMapper.count(siteTables.tag(siteId));
        long fileCount = fileMapper.count(siteTables.file(siteId));
        return new SiteOverview(categoryCount, totalContent, publishedCount, draftCount, pendingCount,
                offlineCount, tagCount, fileCount);
    }

    /** 今日统计：今日浏览量、访客数、IP 数、新增内容数 */
    public TodayStats todayStats(int siteId) {
        StatRecords.Row total = statService.report(siteId, StatService.Range.lastDays(1))
                .get(StatService.TOTAL).get(0);
        long todayContent = 0;
        for (String table : contentTables(siteId)) {
            todayContent += contentMapper.countTodayCreated(table);
        }
        return new TodayStats(total.pv, total.uv, total.ip, todayContent);
    }

    /** 这个站点还没审核的内容一共几条 */
    public long pendingCount(int siteId) {
        long pending = 0;
        for (String table : contentTables(siteId)) {
            pending += contentMapper.countByStatus(table, Content.STATUS_PENDING);
        }
        return pending;
    }

    /** 系统信息：Java 版本、数据库版本、磁盘空间、静态文件夹大小 */
    public SystemInfo systemInfo() {
        File staticFolder = Path.of(staticDir).toAbsolutePath().toFile();
        return new SystemInfo(System.getProperty("java.version"), databaseVersion(),
                folderSize(staticFolder), staticFolder.getFreeSpace(), staticFolder.getTotalSpace());
    }

    /** 这个站点所有栏目数据表的名字，大栏目和下级栏目共用一张表的只算一次 */
    private List<String> contentTables(int siteId) {
        return categoryService.list(siteId).stream()
                .map(Category::getTableName)
                .distinct()
                .toList();
    }

    /** 数据库的名字和版本，例如 MySQL 8.4.0；拿不到就返回"未知" */
    private String databaseVersion() {
        try (Connection connection = dataSource.getConnection()) {
            var meta = connection.getMetaData();
            return meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion();
        } catch (Exception e) {
            return "未知";
        }
    }

    private long folderSize(File folder) {
        if (!folder.isDirectory()) {
            return 0;
        }
        long size = 0;
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                size += file.isDirectory() ? folderSize(file) : file.length();
            }
        }
        return size;
    }

    /** 把字节数写成好读的文字，例如 12.3 MB */
    public static String sizeText(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024L * 1024 * 1024) {
            return String.format("%.1f MB", bytes / (1024.0 * 1024));
        }
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    /** 站点概览的数字。不用 record：页面模板取不到 record 的值 */
    public static final class SiteOverview {

        private final int categoryCount;
        private final long totalContent;
        private final long publishedCount;
        private final long draftCount;
        private final long pendingCount;
        private final long offlineCount;
        private final long tagCount;
        private final long fileCount;

        SiteOverview(int categoryCount, long totalContent, long publishedCount, long draftCount,
                long pendingCount, long offlineCount, long tagCount, long fileCount) {
            this.categoryCount = categoryCount;
            this.totalContent = totalContent;
            this.publishedCount = publishedCount;
            this.draftCount = draftCount;
            this.pendingCount = pendingCount;
            this.offlineCount = offlineCount;
            this.tagCount = tagCount;
            this.fileCount = fileCount;
        }

        public int getCategoryCount() {
            return categoryCount;
        }

        public long getTotalContent() {
            return totalContent;
        }

        public long getPublishedCount() {
            return publishedCount;
        }

        public long getDraftCount() {
            return draftCount;
        }

        public long getPendingCount() {
            return pendingCount;
        }

        public long getOfflineCount() {
            return offlineCount;
        }

        public long getTagCount() {
            return tagCount;
        }

        public long getFileCount() {
            return fileCount;
        }
    }

    /** 今天的几个数 */
    public static final class TodayStats {

        private final long pv;
        private final long uv;
        private final long ip;
        private final long todayContent;

        TodayStats(long pv, long uv, long ip, long todayContent) {
            this.pv = pv;
            this.uv = uv;
            this.ip = ip;
            this.todayContent = todayContent;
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

        public long getTodayContent() {
            return todayContent;
        }
    }

    /** 系统信息的几个数 */
    public static final class SystemInfo {

        private final String javaVersion;
        private final String databaseVersion;
        private final long staticSize;
        private final long diskFree;
        private final long diskTotal;

        SystemInfo(String javaVersion, String databaseVersion, long staticSize, long diskFree, long diskTotal) {
            this.javaVersion = javaVersion;
            this.databaseVersion = databaseVersion;
            this.staticSize = staticSize;
            this.diskFree = diskFree;
            this.diskTotal = diskTotal;
        }

        public String getJavaVersion() {
            return javaVersion;
        }

        public String getDatabaseVersion() {
            return databaseVersion;
        }

        /** 静态文件夹大小，写成文字 */
        public String getStaticSizeText() {
            return sizeText(staticSize);
        }

        /** 磁盘可用空间，写成文字 */
        public String getDiskFreeText() {
            return sizeText(diskFree);
        }

        /** 磁盘总容量，写成文字 */
        public String getDiskTotalText() {
            return sizeText(diskTotal);
        }

        /** 磁盘用掉多少（百分比） */
        public int getDiskUsedPercent() {
            return diskTotal == 0 ? 0 : (int) ((diskTotal - diskFree) * 100 / diskTotal);
        }
    }
}
