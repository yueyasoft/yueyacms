package com.kaifa.cms.template;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.file.ImageType;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.front.ThemeFiles;

/**
 * 模板用的图片和字体（logo、横幅、图标……）：放在站点静态文件夹的 theme 文件夹里，访客直接读。
 * 和内容里的图片不是一回事：这里的文件保持上传时的名字，模板里按名字引用，例如 /theme/logo.png；
 * 再传一个同名的就是把原来的换掉。
 */
@Service
public class ThemeFileService {

    private static final int MAX_MB = 5;
    private static final long MAX_BYTES = MAX_MB * 1024L * 1024;
    /** 这几种图片能从内容上认出来，上传时核对一下 */
    private static final Set<String> CHECKED_EXTENSIONS = Set.of("jpg", "png", "gif", "webp");

    private final StaticStore store;

    public ThemeFileService(StaticStore store) {
        this.store = store;
    }

    /** 站点样式文件夹里的全部文件（样式、脚本也列出来，但只有图片和字体能删），按名字排好。prefix 是站点的前缀 */
    public List<ThemeFile> list(String prefix) {
        List<ThemeFile> files = new ArrayList<>();
        for (String file : store.listFiles(prefix, ThemeFiles.FOLDER)) {
            Path path = store.find(prefix, file);
            if (path == null || !ThemeFiles.accepts(file)) {
                continue;
            }
            long size;
            try {
                size = Files.size(path);
            } catch (IOException e) {
                continue;
            }
            String name = file.substring(ThemeFiles.FOLDER.length() + 1);
            files.add(new ThemeFile(name, "/" + file, size, ThemeFiles.isImage(file), removable(name)));
        }
        return files;
    }

    /** 上传一张图片或一个字体，返回它的网址（例如 /theme/logo.png）。已经有同名的就换掉 */
    public String upload(String prefix, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("文件不能超过 " + MAX_MB + "MB");
        }
        String name = cleanName(file.getOriginalFilename());
        if (!ThemeFiles.acceptsUploadName(name)) {
            throw new BusinessException("这个文件不能上传。文件名只能用英文字母、数字、点、下划线、短横线（例如 logo.png），"
                    + "格式只能是图片（png、jpg、gif、webp、svg、ico）或字体（woff、woff2、ttf）");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传的文件失败，请重试");
        }
        checkContent(name, data);
        String path = ThemeFiles.FOLDER + "/" + name;
        store.write(prefix, path, data);
        return "/" + path;
    }

    /** 删除一个文件。name 是它在样式文件夹里的位置，例如 logo.png、img/banner.jpg。样式和脚本不能在这里删 */
    public void delete(String prefix, String name) {
        String file = ThemeFiles.FOLDER + "/" + name;
        if (!ThemeFiles.accepts(file) || !removable(name) || store.find(prefix, file) == null) {
            throw new BusinessException("文件不存在，或者不能在这里删除");
        }
        store.delete(prefix, file);
    }

    /** 样式和脚本是程序和"站点样式"管的，不让在这里删 */
    private boolean removable(String name) {
        String extension = ThemeFiles.extension(name);
        return ThemeFiles.IMAGE_EXTENSIONS.contains(extension) || ThemeFiles.FONT_EXTENSIONS.contains(extension);
    }

    /** 上传时的文件名：去掉前面的文件夹部分，字母变成小写 */
    private String cleanName(String original) {
        if (original == null) {
            return "";
        }
        String name = original.substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1);
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** 常见的四种图片要名副其实：扩展名说是 png，内容就得是 png */
    private void checkContent(String name, byte[] data) {
        String extension = ThemeFiles.extension(name);
        String expected = "jpeg".equals(extension) ? "jpg" : extension;
        if (!CHECKED_EXTENSIONS.contains(expected)) {
            return;
        }
        ImageType type = ImageType.detect(data);
        if (type == null || !type.getExtension().equals(expected)) {
            throw new BusinessException("这个文件的内容不是 " + extension + " 图片，请换一个");
        }
    }

    /**
     * 样式文件夹里的一个文件，给后台列表页显示用。
     */
    public static final class ThemeFile {

        private final String name;
        private final String url;
        private final long size;
        private final boolean image;
        private final boolean removable;

        ThemeFile(String name, String url, long size, boolean image, boolean removable) {
            this.name = name;
            this.url = url;
            this.size = size;
            this.image = image;
            this.removable = removable;
        }

        /** 它在样式文件夹里的位置，例如 logo.png、img/banner.jpg */
        public String getName() {
            return name;
        }

        /** 模板里引用它用的网址，例如 /theme/logo.png */
        public String getUrl() {
            return url;
        }

        /** 是不是图片 */
        public boolean isImage() {
            return image;
        }

        /** 能不能在后台删 */
        public boolean isRemovable() {
            return removable;
        }

        public String getSizeText() {
            if (size < 1024) {
                return size + " B";
            }
            if (size < 1024 * 1024) {
                return String.format("%.1f KB", size / 1024.0);
            }
            return String.format("%.1f MB", size / (1024.0 * 1024));
        }
    }
}
