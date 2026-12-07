package com.kaifa.cms.content.file;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.field.SiteTables;

/**
 * 上传的业务规则：检查大小和格式，存到硬盘，并在站点自己的附件表里登记。
 */
@Service
public class UploadService {

    private static final long IMAGE_MAX_BYTES = 5L * 1024 * 1024;
    private static final int FILE_MAX_MB = 100;
    private static final long FILE_MAX_BYTES = FILE_MAX_MB * 1024L * 1024;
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
        return store(siteId, file, data, type.getExtension(), UploadFile.TYPE_IMAGE, userId);
    }

    /** 保存一个附件（供人下载的文件），返回它的网址（以 /upload/ 开头）。只收清单里的那些格式 */
    public String saveFile(int siteId, MultipartFile file, long userId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (file.getSize() > FILE_MAX_BYTES) {
            throw new BusinessException("文件不能超过 " + FILE_MAX_MB + "MB");
        }
        String name = originalName(file.getOriginalFilename());
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!FILE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("这种格式的文件不能上传。能传的格式：" + String.join("、", FILE_EXTENSIONS));
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传的文件失败，请重试");
        }
        return store(siteId, file, data, extension, UploadFile.TYPE_FILE, userId);
    }

    /** 存到硬盘，并在站点自己的附件表里登记 */
    private String store(int siteId, MultipartFile file, byte[] data, String extension, String fileType,
            long userId) {
        String path = storage.save(siteId, data, extension);
        UploadFile record = new UploadFile();
        record.setOriginalName(originalName(file.getOriginalFilename()));
        record.setPath(path);
        record.setFileType(fileType);
        record.setFileSize(data.length);
        record.setUploadedBy(userId);
        fileMapper.insert(siteTables.file(siteId), record);
        return path;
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
