package com.kaifa.cms.categorypack;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.sitepack.SitePackage;
import com.kaifa.cms.sitepack.SitePackageZip;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * 栏目包和 zip 压缩文件之间的互相转换。只管"包里有什么、文件名合不合规则"，不碰数据库、不写站点的文件。
 * 文件名的规则和整站包一样（问 SitePackageZip）；读别人给的包时处处设了上限，压缩文件做了手脚也撑不爆内存。
 */
@Component
public class CategoryPackageZip {

    private static final String MANIFEST = "category.json";
    private static final String TEMPLATE_FOLDER = "template/";
    private static final String THEME_FOLDER = "theme/";
    private static final int MAX_ENTRIES = 2000;
    private static final int MAX_MANIFEST_BYTES = 1024 * 1024;
    private static final int MAX_TEMPLATE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_THEME_FILE_BYTES = 5 * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 200L * 1024 * 1024;
    private static final String NOT_A_PACKAGE = "这不是栏目包。请上传在「栏目管理」里点「导出栏目」得到的 zip 文件";

    private final ObjectMapper json;
    private final SitePackageZip siteZip;

    public CategoryPackageZip(ObjectMapper json, SitePackageZip siteZip) {
        this.json = json;
        this.siteZip = siteZip;
    }

    /** 把一个包写成 zip 文件 */
    public void write(CategoryPackage pack, Path target) {
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("format", CategoryPackage.FORMAT);
        manifest.put("version", CategoryPackage.VERSION);
        manifest.put("categories", pack.getCategories());
        try (OutputStream out = Files.newOutputStream(target);
                ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            put(zip, MANIFEST, json.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
            for (Map.Entry<String, String> template : pack.getTemplates().entrySet()) {
                put(zip, TEMPLATE_FOLDER + template.getKey(), template.getValue().getBytes(StandardCharsets.UTF_8));
            }
            for (Map.Entry<String, byte[]> file : pack.getThemeFiles().entrySet()) {
                put(zip, file.getKey(), file.getValue());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("打包失败", e);
        }
    }

    /** 把上传的 zip 文件读成一个包。不是栏目包、里面有不合规则的文件，都报错并说明原因 */
    public CategoryPackage read(Path file) {
        CategoryPackage pack = new CategoryPackage();
        byte[] manifest = null;
        int entries = 0;
        long total = 0;
        try (ZipFile zip = new ZipFile(file.toFile(), StandardCharsets.UTF_8)) {
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                if (++entries > MAX_ENTRIES) {
                    throw new BusinessException("包里的文件太多了，最多 " + MAX_ENTRIES + " 个");
                }
                String name = entry.getName().replace('\\', '/');
                if (name.contains("..")) {
                    throw new BusinessException("包里有不合规则的文件名 " + name + "。" + NOT_A_PACKAGE);
                }
                byte[] data;
                if (name.equals(MANIFEST)) {
                    data = readEntry(zip, entry, name, MAX_MANIFEST_BYTES);
                    manifest = data;
                } else if (name.startsWith(TEMPLATE_FOLDER)) {
                    data = readTemplate(zip, entry, pack, name);
                } else if (name.startsWith(THEME_FOLDER)) {
                    data = readThemeFile(zip, entry, pack, name);
                } else {
                    throw new BusinessException("包里有不认识的文件 " + name + "。" + NOT_A_PACKAGE);
                }
                total += data.length;
                if (total > MAX_TOTAL_BYTES) {
                    throw new BusinessException("包里的文件加起来太大了");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new BusinessException("这个文件打不开。" + NOT_A_PACKAGE);
        }
        if (manifest == null) {
            throw new BusinessException(NOT_A_PACKAGE);
        }
        readManifest(manifest, pack);
        return pack;
    }

    private byte[] readTemplate(ZipFile zip, ZipEntry entry, CategoryPackage pack, String name) throws IOException {
        String file = name.substring(TEMPLATE_FOLDER.length());
        if (!siteZip.acceptsTemplate(file)) {
            throw new BusinessException("包里的模板文件 " + name + " 名字不合规则："
                    + "只能用小写字母、数字、下划线、短横线，以 .ftlh 结尾，不能再套文件夹");
        }
        if (pack.getTemplates().containsKey(file)) {
            throw new BusinessException("包里有重复的模板文件 " + name);
        }
        byte[] data = readEntry(zip, entry, name, MAX_TEMPLATE_BYTES);
        pack.getTemplates().put(file, new String(data, StandardCharsets.UTF_8));
        return data;
    }

    private byte[] readThemeFile(ZipFile zip, ZipEntry entry, CategoryPackage pack, String name) throws IOException {
        if (!siteZip.acceptsThemeFile(name)) {
            throw new BusinessException("包里的文件 " + name + " 不能导入。样式文件夹里只能放这些格式："
                    + "样式（css）、脚本（js）、图片（png、jpg、gif、webp、svg、ico）、字体（woff、woff2、ttf）"
                    + "，名字只能用小写字母、数字、点、下划线、短横线");
        }
        if (pack.getThemeFiles().containsKey(name)) {
            throw new BusinessException("包里有重复的文件 " + name);
        }
        byte[] data = readEntry(zip, entry, name, MAX_THEME_FILE_BYTES);
        pack.getThemeFiles().put(name, data);
        return data;
    }

    private void readManifest(byte[] manifest, CategoryPackage pack) {
        Manifest parsed;
        try {
            parsed = json.readValue(manifest, Manifest.class);
        } catch (JacksonException e) {
            throw new BusinessException("包里的栏目清单（" + MANIFEST + "）读不出来。" + NOT_A_PACKAGE);
        }
        if (parsed == null || !CategoryPackage.FORMAT.equals(parsed.format)) {
            throw new BusinessException(NOT_A_PACKAGE);
        }
        if (parsed.version != CategoryPackage.VERSION) {
            throw new BusinessException("这个包是别的版本的程序导出的（版本 " + parsed.version + "），这里导不进来");
        }
        if (parsed.categories == null || parsed.categories.isEmpty()) {
            throw new BusinessException("包里一个栏目都没有");
        }
        pack.getCategories().addAll(parsed.categories);
    }

    private void put(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }

    /** 读出压缩包里一个文件的内容，超过上限就停下报错（不相信压缩包里自己写的大小） */
    private byte[] readEntry(ZipFile zip, ZipEntry entry, String name, int maxBytes) throws IOException {
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] data = in.readNBytes(maxBytes + 1);
            if (data.length > maxBytes) {
                throw new BusinessException("包里的文件 " + name + " 太大了，最多 " + (maxBytes / 1024 / 1024) + "MB");
            }
            return data;
        }
    }

    /** category.json 的样子 */
    static class Manifest {
        public String format;
        public int version;
        public List<SitePackage.CategoryEntry> categories = new ArrayList<>();
    }
}
