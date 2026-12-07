package com.kaifa.cms.content.file;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.SiteTables;

/**
 * 登记"哪条内容用了哪些上传的图片"。内容每次保存、删除时更新，
 * 附件管理靠这份登记判断一张图能不能删，不用去翻全部内容的正文。
 * 一条内容用"栏目编号 + 内容编号"来指明。登记记在每个站点自己的图片使用表里（见 SiteTables）。
 */
@Service
public class FileUsageService {

    private final FileUsageMapper usageMapper;
    private final UploadStorage uploadStorage;
    private final SiteTables siteTables;

    public FileUsageService(FileUsageMapper usageMapper, UploadStorage uploadStorage, SiteTables siteTables) {
        this.usageMapper = usageMapper;
        this.uploadStorage = uploadStorage;
        this.siteTables = siteTables;
    }

    /**
     * 重新登记一条内容用到的图片。texts 是这条内容里所有可能出现图片地址的文字
     * （缩略图地址、带排版的正文、图片字段的值），里面的空值会被跳过。
     */
    public void record(Category category, long contentId, Collection<String> texts) {
        Set<String> paths = new LinkedHashSet<>();
        for (String text : texts) {
            paths.addAll(uploadStorage.findStoredPaths(text));
        }
        String usage = siteTables.fileUsage(category.getSiteId());
        usageMapper.deleteByContent(usage, category.getId(), contentId);
        if (!paths.isEmpty()) {
            usageMapper.insert(usage, category.getId(), contentId, paths);
        }
    }

    /** 内容被删除后，去掉它的登记 */
    /** 内容移到了同一个站点的别的栏目（编号也变了）：用图片的记录跟过去 */
    public void move(Category from, long fromId, Category to, long toId) {
        usageMapper.move(siteTables.fileUsage(from.getSiteId()), from.getId(), fromId, to.getId(), toId);
    }

    public void clear(Category category, long contentId) {
        usageMapper.deleteByContent(siteTables.fileUsage(category.getSiteId()), category.getId(), contentId);
    }
}
