package com.kaifa.cms.content.field;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.system.site.Site;
import com.kaifa.cms.system.site.SiteMapper;

/**
 * 按站点编号找出这个站点自己的那几张表叫什么（标签表、标签关系表、附件表、图片使用表、友情链接表、
 * 访问日志表、访客记录表、每日统计表，见 SiteTableSql）。
 * 读写这几张表的地方都从这里拿表名，表名拼进语句之前在这里检查过。
 */
@Component
public class SiteTables {

    private final SiteMapper siteMapper;

    public SiteTables(SiteMapper siteMapper) {
        this.siteMapper = siteMapper;
    }

    /** 这个站点的标签表 */
    public String tag(int siteId) {
        return TableSql.table(SiteTableSql.tagTable(prefix(siteId)));
    }

    /** 这个站点的标签关系表 */
    public String tagRelation(int siteId) {
        return TableSql.table(SiteTableSql.tagRelationTable(prefix(siteId)));
    }

    /** 这个站点的附件表 */
    public String file(int siteId) {
        return TableSql.table(SiteTableSql.fileTable(prefix(siteId)));
    }

    /** 这个站点的图片使用表 */
    public String fileUsage(int siteId) {
        return TableSql.table(SiteTableSql.fileUsageTable(prefix(siteId)));
    }

    /** 这个站点的友情链接表 */
    public String link(int siteId) {
        return TableSql.table(SiteTableSql.linkTable(prefix(siteId)));
    }

    /** 这个站点的访问日志表 */
    public String accessLog(int siteId) {
        return TableSql.table(SiteTableSql.accessLogTable(prefix(siteId)));
    }

    /** 这个站点的访客记录表 */
    public String visit(int siteId) {
        return TableSql.table(SiteTableSql.visitTable(prefix(siteId)));
    }

    /** 这个站点的每日统计表 */
    public String statDaily(int siteId) {
        return TableSql.table(SiteTableSql.statDailyTable(prefix(siteId)));
    }

    private String prefix(int siteId) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException("站点不存在，可能已被删除");
        }
        return site.getPrefix();
    }
}
