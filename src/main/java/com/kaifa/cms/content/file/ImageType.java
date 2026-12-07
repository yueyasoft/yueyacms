package com.kaifa.cms.content.file;

import java.nio.charset.StandardCharsets;

/**
 * 允许上传的图片格式。靠文件开头的几个字节认格式，不相信上传时的文件名。
 */
public enum ImageType {

    JPEG("jpg"),
    PNG("png"),
    GIF("gif"),
    WEBP("webp");

    private static final byte[] PNG_HEAD = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };

    private final String extension;

    ImageType(String extension) {
        this.extension = extension;
    }

    /** 保存文件时用的扩展名 */
    public String getExtension() {
        return extension;
    }

    /** 根据文件内容判断图片格式，不是允许的图片返回 null */
    public static ImageType detect(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return JPEG;
        }
        if (startsWith(data, 0, PNG_HEAD)) {
            return PNG;
        }
        if (startsWith(data, 0, ascii("GIF87a")) || startsWith(data, 0, ascii("GIF89a"))) {
            return GIF;
        }
        if (startsWith(data, 0, ascii("RIFF")) && startsWith(data, 8, ascii("WEBP"))) {
            return WEBP;
        }
        return null;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static boolean startsWith(byte[] data, int offset, byte[] head) {
        if (data.length < offset + head.length) {
            return false;
        }
        for (int i = 0; i < head.length; i++) {
            if (data[offset + i] != head[i]) {
                return false;
            }
        }
        return true;
    }
}
