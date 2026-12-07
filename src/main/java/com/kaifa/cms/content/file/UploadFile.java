package com.kaifa.cms.content.file;

import java.time.LocalDateTime;

import com.kaifa.cms.common.TimeText;

/**
 * 一条上传记录，对应站点自己的附件表。
 */
public class UploadFile {

    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_FILE = "file";

    private Long id;
    private String originalName;
    private String path;
    private String fileType;
    private long fileSize;
    private Long uploadedBy;
    private LocalDateTime createdAt;
    /** 上传人的登录账号，只在列表里显示用，不存进附件表 */
    private String uploaderName;
    /** 有几条内容在用它（当缩略图、插在正文里、或填在图片字段里），只在列表里显示用，不存进附件表 */
    private int usedCount;

    public boolean isImage() {
        return TYPE_IMAGE.equals(fileType);
    }

    /** 大小的文字形式，例如 23.4 KB、1.2 MB */
    public String getSizeText() {
        if (fileSize < 1024) {
            return fileSize + " B";
        }
        if (fileSize < 1024 * 1024) {
            return String.format("%.1f KB", fileSize / 1024.0);
        }
        return String.format("%.1f MB", fileSize / (1024.0 * 1024));
    }

    /** 上传时间的文字形式 */
    public String getCreatedAtText() {
        return TimeText.format(createdAt);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public Long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(Long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(String uploaderName) {
        this.uploaderName = uploaderName;
    }

    public int getUsedCount() {
        return usedCount;
    }

    public void setUsedCount(int usedCount) {
        this.usedCount = usedCount;
    }
}
