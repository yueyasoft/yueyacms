package com.kaifa.cms.content.file;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.field.SiteTables;

/**
 * 上传的业务规则：检查大小和格式，存到硬盘，并在站点自己的附件表里登记。
 * 附件最大多大由 cms.upload.file-max-mb 定，在 TusUploadController 收文件时就拦住。
 */
@Service
public class UploadService {

    private static final long IMAGE_MAX_BYTES = 5L * 1024 * 1024;
    /** 附件能传的格式。网页、脚本这类能在浏览器里运行的格式不收 */
    private static final List<String> FILE_EXTENSIONS = List.of("zip", "rar", "7z", "pdf", "doc", "docx", "xls",
            "xlsx", "ppt", "pptx", "txt", "csv", "apk", "exe", "msi", "dmg", "mp3", "mp4");
    private static final int ORIGINAL_NAME_MAX_LENGTH = 200;
    private static final String DEFAULT_ORIGINAL_NAME = "未命名";

    private final UploadStorage storage;
    private final UploadFileMapper fileMapper;
    private final SiteTables siteTables;

    public UploadService(UploadStorage storage, UploadFileMapper fileMapper, SiteTables siteTables) {
        this.storage = storage;
        this.fileMapper = fileMapper;
        this.siteTables = siteTables;
    }

    /** 保存一张图片，返回它的网址（以 /upload/ 开头） */
    public String saveImage(int siteId, MultipartFile file, long userId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        if (file.getSize() > IMAGE_MAX_BYTES) {
            throw new BusinessException("图片不能超过 5MB");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传的图片失败，请重试");
        }
        ImageType type = ImageType.detect(data);
        if (type == null) {
            throw new BusinessException("只能上传 jpg、png、gif、webp 格式的图片");
        }
        String path = storage.save(siteId, data, type.getExtension());
        register(siteId, file.getOriginalFilename(), path, UploadFile.TYPE_IMAGE, data.length, userId);
        return path;
    }

    /** 附件的文件名能不能收：只收清单里的那些格式，不能收就报错。返回它的扩展名（小写） */
    public String checkFileName(String fileName) {
        String name = originalName(fileName);
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!FILE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("这种格式的文件不能上传。能传的格式：" + String.join("、", FILE_EXTENSIONS));
        }
        return extension;
    }

    /**
     * 保存一个附件（供人下载的文件），返回它的网址（以 /upload/ 开头）。只收清单里的那些格式。
     * 内容一路读一路存，不整个放进内存，多大的文件都一样。fileName 是上传时的文件名，size 是文件的字节数
     */
    public String saveFile(int siteId, String fileName, InputStream data, long size, long userId) {
        String extension = checkFileName(fileName);
        String path = storage.save(siteId, data, extension);
        register(siteId, fileName, path, UploadFile.TYPE_FILE, size, userId);
        return path;
    }

    /** 在站点自己的附件表里登记 */
    private void register(int siteId, String fileName, String path, String fileType, long size, long userId) {
        UploadFile record = new UploadFile();
        record.setOriginalName(originalName(fileName));
        record.setPath(path);
        record.setFileType(fileType);
        record.setFileSize(size);
        record.setUploadedBy(userId);
        fileMapper.insert(siteTables.file(siteId), record);
    }

    /** 上传时的文件名只用来登记：去掉前面的文件夹部分，太长就截断 */
    private String originalName(String name) {
        if (name == null) {
            return DEFAULT_ORIGINAL_NAME;
        }
        String cleaned = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).trim();
        if (cleaned.isEmpty()) {
            return DEFAULT_ORIGINAL_NAME;
        }
        return cleaned.length() > ORIGINAL_NAME_MAX_LENGTH ? cleaned.substring(0, ORIGINAL_NAME_MAX_LENGTH) : cleaned;
    }
}
