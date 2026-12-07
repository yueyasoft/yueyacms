package com.kaifa.cms.template;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.kaifa.cms.common.AtomicFiles;

/**
 * 模板文件在硬盘上的存放，以及"哪个模板文件叫什么名字"的规则。全程序只有这里知道模板文件的名字。
 * 模板文件夹里每个站点一个子文件夹，名字就是站点的前缀（域名），这个站点的模板全在里面，例如 template/127.0.0.1/：
 * 栏目用的模板分三种，文件名说明了它是哪一种，栏目记着自己用的是哪个文件（见 Category），几个栏目可以共用一个：
 * 列表模板 list_名字.ftlh、单页模板 page_名字.ftlh、内容模板 detail_栏目类型_名字.ftlh（内容模板要用栏目类型自己的字段，
 * 所以只能给同类型的栏目用）；名字只能用小写字母、数字和短横线；
 * 站点固定的八个公用模板：home.ftlh（首页）、layout.ftlh（公共外框）、header.ftlh（页头导航）、footer.ftlh（底部）、
 * links.ftlh（友情链接，由首页模板引入）、tag.ftlh（标签页）、search.ftlh（搜索结果页）、404.ftlh（找不到页面）；
 * 用户自己起名新建的公用模板：名字.ftlh，名字里没有下划线，所以不会和栏目模板撞名（见 SharedTemplateService）。
 * 这里说的"文件名"都带着站点的子文件夹，例如 127.0.0.1/home.ftlh。
 * 模板文件夹里只有页面模板，访客读不到；站点的样式是访客直接读的文件，不在这里，在静态目录里（见 SiteAssets）。
 * 文件第一次用到时还不存在，就从程序自带的默认模板（site-template）复制一份。
 */
@Component
public class SiteTemplateStore {

    /** 栏目的两种模板 */
    public static final String LIST = "list";
    public static final String DETAIL = "detail";
    /** 单页栏目的模板：单页栏目不发内容，栏目页就是这一个模板 */
    public static final String PAGE = "page";
    /** 站点固定的几种公用模板 */
    public static final String HOME = "home";
    public static final String LAYOUT = "layout";
    public static final String HEADER = "header";
    public static final String FOOTER = "footer";
    public static final String LINKS = "links";
    public static final String TAG = "tag";
    public static final String SEARCH = "search";
    public static final String NOT_FOUND = "404";
    public static final List<String> SITE_KINDS = List.of(HOME, LAYOUT, HEADER, FOOTER, LINKS, TAG,
            SEARCH, NOT_FOUND);

    private static final String TEMPLATE_SUFFIX = ".ftlh";
    /** 栏目模板的名字（文件名里种类、类型后面那一段） */
    private static final Pattern TEMPLATE_NAME = Pattern.compile("[a-z0-9][a-z0-9-]{0,49}");
    /** 栏目类型的代号 */
    private static final Pattern TYPE_CODE = Pattern.compile("[a-z][a-z0-9]{0,29}");
    /** 三种栏目模板没有文件时照着复制的默认模板 */
    private static final Map<String, String> DEFAULT_FILES = Map.of(
            LIST, "list.ftlh", DETAIL, "detail.ftlh", PAGE, "list-single.ftlh");
    private static final String DEFAULTS_LOCATION = "site-template/";
    /**
     * 程序自带的模板占用的文件夹名（后台页面、通用的翻页条在里面）。
     * 站点的域名不能叫这些名字，不然它的模板文件夹会和自带的混在一起。
     */
    public static final List<String> RESERVED_FOLDERS = List.of("admin", "common");
    /**
     * 防一手：文件名只能是"站点文件夹/文件"这个样子（检查写法用的临时文件没有文件夹），
     * 而且不能有连着的两个点，所以不可能读写到模板文件夹外面去
     */
    private static final Pattern FILE_NAME = Pattern.compile(
            "(?:[a-z0-9][a-z0-9._-]{0,180}/)?[a-z0-9][a-z0-9._-]{0,180}\\.ftlh");

    private final Path root;

    public SiteTemplateStore(@Value("${cms.template-dir}") String templateDir) {
        this.root = Path.of(templateDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("无法创建模板文件夹：" + root, e);
        }
    }

    /** 模板文件夹在硬盘上的位置 */
    public Path getRoot() {
        return root;
    }

    /**
     * 一个栏目模板：file 是文件名（不带站点文件夹），kind 是 LIST、DETAIL 或 PAGE，
     * typeCode 是内容模板能给哪种栏目用（别的两种是 null），name 是文件名里最后那段名字
     */
    public record CategoryTemplate(String file, String kind, String typeCode, String name) {
    }

    /** 栏目模板的名字合不合规则：小写字母、数字、短横线，以字母或数字开头，最长 50 个字符 */
    public static boolean isValidName(String name) {
        return name != null && TEMPLATE_NAME.matcher(name).matches();
    }

    /** 栏目模板的文件名（不带站点文件夹）。kind 是 LIST、DETAIL 或 PAGE，typeCode 只有内容模板用得上 */
    public String categoryTemplateFile(String kind, String typeCode, String name) {
        if (DETAIL.equals(kind)) {
            return DETAIL + "_" + typeCode + "_" + name + TEMPLATE_SUFFIX;
        }
        return kind + "_" + name + TEMPLATE_SUFFIX;
    }

    /** 从文件名认出是哪种栏目模板；不是栏目模板（公用模板、写法不对的名字）返回 null */
    public CategoryTemplate parseCategoryTemplate(String file) {
        if (file == null || !file.endsWith(TEMPLATE_SUFFIX)) {
            return null;
        }
        String[] parts = viewName(file).split("_", -1);
        if (parts.length == 2 && (LIST.equals(parts[0]) || PAGE.equals(parts[0])) && isValidName(parts[1])) {
            return new CategoryTemplate(file, parts[0], null, parts[1]);
        }
        if (parts.length == 3 && DETAIL.equals(parts[0]) && TYPE_CODE.matcher(parts[1]).matches()
                && isValidName(parts[2])) {
            return new CategoryTemplate(file, DETAIL, parts[1], parts[2]);
        }
        return null;
    }

    /** 站点文件夹里全部的栏目模板，按文件名排好 */
    public List<CategoryTemplate> categoryTemplates(String prefix) {
        return fileNames(prefix).stream().map(this::parseCategoryTemplate).filter(Objects::nonNull).toList();
    }

    /** 某种栏目模板没有文件时照着复制的默认模板的文件名 */
    public String defaultFor(String kind) {
        return DEFAULT_FILES.get(kind);
    }

    /** 以前的栏目模板文件名：栏目英文代号_list.ftlh、栏目英文代号_detail.ftlh。以前建的栏目、以前导出的整站包里还是这个名字 */
    public String legacyCategoryFile(String categoryCode, String kind) {
        return categoryCode + "_" + kind + TEMPLATE_SUFFIX;
    }

    /** 站点的某个公用模板的文件名。kind 是 SITE_KINDS 里的一个，或者用户自己起的名字 */
    public String siteFile(String prefix, String kind) {
        return prefix + "/" + kind + TEMPLATE_SUFFIX;
    }

    /** 站点文件夹里用户自己新建的公用模板的名字（不带 .ftlh），按名字排好：不是固定的那几个，也不是栏目的模板 */
    public List<String> customNames(String prefix) {
        Path folder = root.resolve(prefix);
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(TEMPLATE_SUFFIX))
                    .map(this::viewName)
                    .filter(name -> !name.contains("_") && !SITE_KINDS.contains(name))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("读取模板文件夹失败：" + prefix, e);
        }
    }

    /** 站点文件夹里全部模板文件的名字（带 .ftlh，不带文件夹），按名字排好。导出站点模板时用 */
    public List<String> fileNames(String prefix) {
        Path folder = root.resolve(prefix);
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(TEMPLATE_SUFFIX))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("读取模板文件夹失败：" + prefix, e);
        }
    }

    /** 站点的前缀变了：把它的模板文件夹改成新名字。原来的文件夹不存在、或者新名字已经有了，就什么都不做 */
    public void renameSite(String oldPrefix, String newPrefix) {
        Path source = root.resolve(oldPrefix);
        Path target = root.resolve(newPrefix);
        if (!Files.isDirectory(source) || Files.exists(target)) {
            return;
        }
        try {
            Files.move(source, target);
        } catch (IOException e) {
            throw new UncheckedIOException("模板文件夹改名失败：" + oldPrefix, e);
        }
    }

    /** 站点删除以后，把它的模板文件夹连里面的文件一起删掉 */
    public void deleteSite(String prefix) {
        Path folder = root.resolve(prefix);
        if (folder.equals(root) || !Files.isDirectory(folder)) {
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.toList()) {
                Files.deleteIfExists(file);
            }
            Files.deleteIfExists(folder);
        } catch (IOException e) {
            throw new UncheckedIOException("删除模板文件夹失败：" + prefix, e);
        }
    }

    /** 模板文件交给页面引擎时用的名字：去掉后面的 .ftlh */
    public String viewName(String file) {
        return file.substring(0, file.length() - TEMPLATE_SUFFIX.length());
    }

    /** 站点公共的几个模板，哪个还没有就从默认模板复制一份；已经有的不动 */
    public void ensureSiteFiles(String prefix) {
        for (String kind : SITE_KINDS) {
            copyDefaultIfMissing(siteFile(prefix, kind), kind + TEMPLATE_SUFFIX);
        }
    }

    /** 某个文件还没有时，从程序自带的默认模板复制一份。defaultName 是默认模板的文件名 */
    public void ensureFile(String file, String defaultName) {
        copyDefaultIfMissing(file, defaultName);
    }

    /** 读程序自带的某个默认文件（默认模板、默认样式、前台脚本）的内容，name 是文件名，例如 list-single.ftlh */
    public String readDefault(String name) {
        try (InputStream in = new ClassPathResource(DEFAULTS_LOCATION + name).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("读取默认模板失败：" + name, e);
        }
    }

    public boolean exists(String file) {
        return Files.isRegularFile(path(file));
    }

    public String read(String file) {
        try {
            return Files.readString(path(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("读取模板文件失败：" + file, e);
        }
    }

    /** 写文件：先写到旁边的临时文件，写完再一下子换上去，访客不会读到写了一半的模板 */
    public void write(String file, String content) {
        try {
            AtomicFiles.write(path(file), content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("保存模板文件失败：" + file, e);
        }
    }

    /** 改文件名。原来的文件不存在、或者新名字已经有文件了，就什么都不做 */
    public void rename(String from, String to) {
        Path source = path(from);
        Path target = path(to);
        if (!Files.isRegularFile(source) || Files.exists(target)) {
            return;
        }
        try {
            Files.createDirectories(target.getParent());
            Files.move(source, target);
            deleteFolderIfEmpty(source.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("模板文件改名失败：" + from, e);
        }
    }

    /** 删文件。站点的子文件夹删空了就一起删掉 */
    public void delete(String file) {
        Path target = path(file);
        try {
            Files.deleteIfExists(target);
            deleteFolderIfEmpty(target.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("删除模板文件失败：" + file, e);
        }
    }

    /** 站点的子文件夹里一个文件都没有了就删掉它；模板文件夹自己不删 */
    private void deleteFolderIfEmpty(Path folder) throws IOException {
        if (folder.equals(root) || !Files.isDirectory(folder)) {
            return;
        }
        try (Stream<Path> files = Files.list(folder)) {
            if (files.findAny().isPresent()) {
                return;
            }
        }
        Files.deleteIfExists(folder);
    }

    private void copyDefaultIfMissing(String file, String defaultName) {
        Path target = path(file);
        if (Files.exists(target)) {
            return;
        }
        try (InputStream in = new ClassPathResource(DEFAULTS_LOCATION + defaultName).getInputStream()) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
        } catch (IOException e) {
            throw new UncheckedIOException("准备模板文件失败：" + file, e);
        }
    }

    private Path path(String file) {
        if (file == null || !FILE_NAME.matcher(file).matches() || file.contains("..")) {
            throw new IllegalArgumentException("模板文件名不合规则：" + file);
        }
        return root.resolve(file);
    }
}
