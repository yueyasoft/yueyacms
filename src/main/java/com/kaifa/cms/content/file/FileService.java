package com.kaifa.cms.content.file;

import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.content.field.SiteTables;

/**
 * 附件管理的业务规则：分页查看上传过的文件，删除没有内容在用的文件。
 * 上传不在这里，在 UploadService。
 */
@Service
public class FileService {

    private static final int PAGE_SIZE = 20;

    private final UploadFileMapper fileMapper;
    private final UploadStorage storage;
    private final SiteTables siteTables;

    public FileService(UploadFileMapper fileMapper, UploadStorage storage, SiteTables siteTables) {
        this.fileMapper = fileMapper;
        this.storage = storage;
        this.siteTables = siteTables;
    }

    public PageResult<UploadFile> page(int siteId, int page) {
        long total = fileMapper.count(siteTables.file(siteId));
        int validPage = PageResult.clampPage(page, PAGE_SIZE, total);
        List<UploadFile> items = fileMapper.findPage(siteTables.file(siteId), siteTables.fileUsage(siteId),
                PageResult.offset(validPage, PAGE_SIZE), PAGE_SIZE);
        return new PageResult<>(items, validPage, PAGE_SIZE, total);
    }

    /** 删除一个附件：硬盘上的文件和登记记录一起删，返回被删掉的那个附件。还有内容在用的不允许删 */
    public UploadFile delete(int siteId, long id) {
        UploadFile file = fileMapper.findById(siteTables.file(siteId), siteTables.fileUsage(siteId), id);
        if (file == null) {
            throw new BusinessException("附件不存在，可能已被删除");
        }
        if (file.getUsedCount() > 0) {
            throw new BusinessException("还有 " + file.getUsedCount() + " 条内容在用它，不能删除");
        }
        // 先删硬盘上的文件，删不掉就保留登记记录，方便以后再删
        try {
            storage.delete(siteId, file.getPath());
        } catch (UncheckedIOException | IllegalArgumentException e) {
            throw new BusinessException("硬盘上的文件删除失败，请稍后再试");
        }
        fileMapper.delete(siteTables.file(siteId), id);
        return file;
    }
}
