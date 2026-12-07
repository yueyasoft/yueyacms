package com.kaifa.cms.sitepack;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.file.UploadStorage;
import com.kaifa.cms.front.ThemeFiles;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * 站点数据包和 zip 压缩文件之间的互相转换。只管"包里有什么、文件叫什么名字合不合规则"，
 * 不碰数据库、不写站点的文件；栏目能不能建、数据能不能插由 SitePackageService 管。
 * 读别人给的包时处处设了上限（文件个数、每个文件多大、一共多大），压缩文件做了手脚也撑不爆内存。
 */
@Component
public class SitePackageZip {

    private static final String MANIFEST = "site.json";
    private static final String TEMPLATE_FOLDER = "template/";
    private static final String THEME_FOLDER = "theme/";
    private static final String UPLOAD_FOLDER = "upload/";
    private static final String CONTENT_FOLDER = "content/";
    private static final String DATA_FOLDER = "data/";
    /** 模板文件的名字：小写字母、数字、下划线、短横线，以 .ftlh 结尾，不带文件夹 */
    private static final Pattern TEMPLATE_NAME = Pattern.compile("[a-z0-9][a-z0-9_-]{0,100}\\.ftlh");
    /** 零散的表在包里的文件名：代号 → 文件名 */
    private static final Map<String, String> DATA_FILES = dataFiles();
    private static final Map<String, String> DATA_KEYS = dataKeys();
    /** 以前导出的包里还有字典（data/dictionary.json），现在没有字典功能了，导入时跳过它 */
    private static final String OLD_DICTIONARY_FILE = "dictionary.json";
    private static final int MAX_ENTRIES = 50000;
    private static final int MAX_MANIFEST_BYTES = 4 * 1024 * 1024;
    private static final int MAX_TEMPLATE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_THEME_FILE_BYTES = 5 * 1024 * 1024;
    private static final int MAX_UPLOAD_FILE_BYTES = 200 * 1024 * 1024;
    private static final int MAX_JSON_BYTES = 256 * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 4L * 1024 * 1024 * 1024;
    private static final String NOT_A_PACKAGE = "这不是站点数据包。请上传在「站点管理」里点「导出」得到的 zip 文件";

    private final ObjectMapper json;

    public SitePackageZip(ObjectMapper json) {
        this.json = json;
    }

    /** 这个模板文件能不能装进包里（看名字）。name 是不带文件夹的文件名，例如 home.ftlh */
    public boolean acceptsTemplate(String name) {
        return TEMPLATE_NAME.matcher(name).matches();
    }

    /** 样式文件夹里的这个文件能不能装进包里（看名字和格式）。file 是它在站点静态文件夹里的位置 */
    public boolean acceptsThemeFile(String file) {
        return ThemeFiles.accepts(file);
    }

    /**
     * 把一个包写成 zip 文件。内容数据和零散表由调用方现读现给（contents、data），
     * 一张表一张表写进去，整站内容再多也不会整个放进内存。
     */
    public void write(SitePackage sitePackage, Path target, RowProvider contents, RowProvider data) {
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("format", SitePackage.FORMAT);
        manifest.put("version", SitePackage.VERSION);
        manifest.put("site", sitePackage.getSite());
        manifest.put("categories", sitePackage.getCategories());
        try (OutputStream out = Files.newOutputStream(target);
                ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            put(zip, MANIFEST, json.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
            for (SitePackage.CategoryEntry category : sitePackage.getCategories()) {
                writeJsonArray(zip, CONTENT_FOLDER + category.getCode() + ".json",
                        contents.rows(category.getCode()));
            }
            for (Map.Entry<String, String> file : DATA_FILES.entrySet()) {
                writeJsonArray(zip, DATA_FOLDER + file.getValue(), data.rows(file.getKey()));
            }
            for (Map.Entry<String, String> template : sitePackage.getTemplates().entrySet()) {
                put(zip, TEMPLATE_FOLDER + template.getKey(),
                        template.getValue().getBytes(StandardCharsets.UTF_8));
            }
            for (Map.Entry<String, byte[]> file : sitePackage.getThemeFiles().entrySet()) {
                put(zip, file.getKey(), file.getValue());
            }
            for (Map.Entry<String, byte[]> file : sitePackage.getUploadFiles().entrySet()) {
                put(zip, file.getKey(), file.getValue());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("打包失败", e);
        }
    }

    /** 把上传的 zip 文件读成一个包。不是站点数据包、里面有不合规则的文件，都报错并说明原因 */
    public SitePackage read(Path file) {
        SitePackage sitePackage = new SitePackage();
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
                EntryData source = maxBytes -> readEntry(zip, entry, name, maxBytes);
                byte[] data;
                if (name.equals(MANIFEST)) {
                    if (manifest != null) {
                        throw new BusinessException("包里有两份 " + MANIFEST + "。" + NOT_A_PACKAGE);
                    }
                    manifest = source.read(MAX_MANIFEST_BYTES);
                    data = manifest;
                } else {
                    data = readFile(source, sitePackage, name);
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
        readManifest(manifest, sitePackage);
        return sitePackage;
    }

    /**
     * 读程序自带的默认站点（第一次安装时用）。files 是"文件名 → 内容"，文件名和 zip 包里的一样
     * （site.json、content/栏目代号.json、data/……、template/、theme/、upload/），检查的规矩也和读 zip 一样
     */
    public SitePackage read(Map<String, byte[]> files) {
        SitePackage sitePackage = new SitePackage();
        try {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                if (!file.getKey().equals(MANIFEST)) {
                    byte[] bytes = file.getValue();
                    readFile(maxBytes -> bytes, sitePackage, file.getKey());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("读默认站点的数据失败", e);
        }
        byte[] manifest = files.get(MANIFEST);
        if (manifest == null) {
            throw new BusinessException(NOT_A_PACKAGE);
        }
        readManifest(manifest, sitePackage);
        return sitePackage;
    }

    /**
     * 把整个 zip 包原样放进 folder：站点清单、各栏目的内容、零散的表、模板、样式文件夹里的文件、上传的文件。
     * folder 里原来的东西先全部清掉，站点里删掉的东西不会留在里面。导出默认站点时用
     */
    public void extractAll(Path zipFile, Path folder) {
        try {
            if (Files.isDirectory(folder)) {
                try (var old = Files.walk(folder)) {
                    for (Path path : old.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(path);
                    }
                }
            }
            Path root = folder.toAbsolutePath().normalize();
            try (ZipFile zip = new ZipFile(zipFile.toFile(), StandardCharsets.UTF_8)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory()) {
                        continue;
                    }
                    // 包是程序自己刚生成的，这里再挡一下：文件只能放在 folder 里面
                    Path target = root.resolve(entry.getName()).normalize();
                    if (!target.startsWith(root)) {
                        throw new IllegalStateException("包里有不合规则的文件名：" + entry.getName());
                    }
                    Files.createDirectories(target.getParent());
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.copy(in, target);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("放出站点数据包失败：" + folder, e);
        }
    }

    /** 从文件夹里读出整个包（extractAll 放出来的那些），给 read(Map) 用：文件名 → 内容 */
    public Map<String, byte[]> readFolder(Path folder) {
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (var walk = Files.walk(folder)) {
            for (Path path : walk.filter(Files::isRegularFile).sorted().toList()) {
                files.put(folder.relativize(path).toString().replace('\\', '/'), Files.readAllBytes(path));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("读站点数据包失败：" + folder, e);
        }
        return files;
    }

    /** 包里除了站点清单以外的一个文件：按它在哪个文件夹分给对应的读法 */
    private byte[] readFile(EntryData entry, SitePackage sitePackage, String name) throws IOException {
        if (name.startsWith(TEMPLATE_FOLDER)) {
            return readTemplate(entry, sitePackage, name);
        }
        if (name.startsWith(THEME_FOLDER)) {
            return readThemeFile(entry, sitePackage, name);
        }
        if (name.startsWith(UPLOAD_FOLDER)) {
            return readUploadFile(entry, sitePackage, name);
        }
        if (name.startsWith(CONTENT_FOLDER)) {
            return readContent(entry, sitePackage, name);
        }
        if (name.startsWith(DATA_FOLDER)) {
            return readData(entry, sitePackage, name);
        }
        throw new BusinessException("包里有不认识的文件 " + name + "。" + NOT_A_PACKAGE);
    }

    /** 包里一个文件的内容，读的时候给出最多读多少字节，超了报错 */
    @FunctionalInterface
    private interface EntryData {
        byte[] read(int maxBytes) throws IOException;
    }

    private byte[] readTemplate(EntryData entry, SitePackage sitePackage, String name)
            throws IOException {
        String file = name.substring(TEMPLATE_FOLDER.length());
        if (!TEMPLATE_NAME.matcher(file).matches()) {
            throw new BusinessException("包里的模板文件 " + name + " 名字不合规则："
                    + "只能用小写字母、数字、下划线、短横线，以 .ftlh 结尾，不能再套文件夹");
        }
        if (sitePackage.getTemplates().containsKey(file)) {
            throw new BusinessException("包里有重复的模板文件 " + name);
        }
        byte[] data = entry.read(MAX_TEMPLATE_BYTES);
        sitePackage.getTemplates().put(file, new String(data, StandardCharsets.UTF_8));
        return data;
    }

    private byte[] readThemeFile(EntryData entry, SitePackage sitePackage, String name)
            throws IOException {
        if (!acceptsThemeFile(name)) {
            throw new BusinessException("包里的文件 " + name + " 不能导入。样式文件夹里只能放这些格式："
                    + "样式（css）、脚本（js）、图片（png、jpg、gif、webp、svg、ico）、字体（woff、woff2、ttf）"
                    + "，名字只能用小写字母、数字、点、下划线、短横线");
        }
        if (sitePackage.getThemeFiles().containsKey(name)) {
            throw new BusinessException("包里有重复的文件 " + name);
        }
        byte[] data = entry.read(MAX_THEME_FILE_BYTES);
        sitePackage.getThemeFiles().put(name, data);
        return data;
    }

    private byte[] readUploadFile(EntryData entry, SitePackage sitePackage, String name)
            throws IOException {
        if (!UploadStorage.isStoredFile(name)) {
            throw new BusinessException("包里的上传文件 " + name + " 名字不合规则。" + NOT_A_PACKAGE);
        }
        if (sitePackage.getUploadFiles().containsKey(name)) {
            throw new BusinessException("包里有重复的文件 " + name);
        }
        byte[] data = entry.read(MAX_UPLOAD_FILE_BYTES);
        sitePackage.getUploadFiles().put(name, data);
        return data;
    }

    private byte[] readContent(EntryData entry, SitePackage sitePackage, String name)
            throws IOException {
        String file = name.substring(CONTENT_FOLDER.length());
        if (!file.endsWith(".json")) {
            throw new BusinessException("包里的内容文件 " + name + " 名字不对。" + NOT_A_PACKAGE);
        }
        String code = file.substring(0, file.length() - ".json".length());
        if (!CategoryService.CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("包里的内容文件 " + name + " 名字不对。" + NOT_A_PACKAGE);
        }
        if (sitePackage.getContents().containsKey(code)) {
            throw new BusinessException("包里有重复的内容文件 " + name);
        }
        byte[] data = entry.read(MAX_JSON_BYTES);
        sitePackage.getContents().put(code, readArray(data, name));
        return data;
    }

    private byte[] readData(EntryData entry, SitePackage sitePackage, String name)
            throws IOException {
        String file = name.substring(DATA_FOLDER.length());
        String key = DATA_KEYS.get(file);
        if (key == null && OLD_DICTIONARY_FILE.equals(file)) {
            return new byte[0];
        }
        if (key == null) {
            throw new BusinessException("包里有不认识的文件 " + name + "。" + NOT_A_PACKAGE);
        }
        if (sitePackage.getData().containsKey(key)) {
            throw new BusinessException("包里有重复的文件 " + name);
        }
        byte[] data = entry.read(MAX_JSON_BYTES);
        sitePackage.getData().put(key, readArray(data, name));
        return data;
    }

    private List<Map<String, String>> readArray(byte[] data, String name) {
        try {
            List<Map<String, String>> rows = json.readValue(data,
                    new TypeReference<List<Map<String, String>>>() {
                    });
            return rows == null ? List.of() : rows;
        } catch (JacksonException e) {
            throw new BusinessException("包里的 " + name + " 读不出来。" + NOT_A_PACKAGE);
        }
    }

    private void readManifest(byte[] manifest, SitePackage sitePackage) {
        Manifest parsed;
        try {
            parsed = json.readValue(manifest, Manifest.class);
        } catch (JacksonException e) {
            throw new BusinessException("包里的站点清单（" + MANIFEST + "）读不出来。" + NOT_A_PACKAGE);
        }
        if (parsed == null || !SitePackage.FORMAT.equals(parsed.format)) {
            throw new BusinessException(NOT_A_PACKAGE);
        }
        if (parsed.version != SitePackage.VERSION) {
            throw new BusinessException("这个包是别的版本的程序导出的（版本 " + parsed.version + "），这里导不进来");
        }
        if (parsed.site != null) {
            sitePackage.setSite(parsed.site);
        }
        sitePackage.getCategories().addAll(parsed.categories == null ? List.of() : parsed.categories);
    }

    /** 写一个 JSON 数组：一条一条写进压缩包，不把整个数组拼成一个字符串 */
    private void writeJsonArray(ZipOutputStream zip, String name, List<Map<String, String>> rows)
            throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write('[');
        boolean first = true;
        for (Map<String, String> row : rows) {
            if (!first) {
                zip.write(',');
            }
            zip.write(json.writeValueAsBytes(row));
            first = false;
        }
        zip.write(']');
        zip.closeEntry();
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

    private static Map<String, String> dataFiles() {
        Map<String, String> files = new LinkedHashMap<>();
        files.put(SitePackage.TAGS, "tags.json");
        files.put(SitePackage.CONTENT_TAG, "content-tag.json");
        files.put(SitePackage.FILES, "files.json");
        files.put(SitePackage.FILE_USAGE, "file-usage.json");
        files.put(SitePackage.LINKS, "links.json");
        return Collections.unmodifiableMap(files);
    }

    private static Map<String, String> dataKeys() {
        Map<String, String> keys = new LinkedHashMap<>();
        DATA_FILES.forEach((key, file) -> keys.put(file, key));
        return Collections.unmodifiableMap(keys);
    }

    /** 现读现给：按栏目英文代号或零散表代号，给出一张表的全部数据 */
    @FunctionalInterface
    public interface RowProvider {
        List<Map<String, String>> rows(String key);
    }

    /** site.json 的样子 */
    static class Manifest {
        public String format;
        public int version;
        public SitePackage.SiteSettings site;
        public List<SitePackage.CategoryEntry> categories = new ArrayList<>();
    }
}
