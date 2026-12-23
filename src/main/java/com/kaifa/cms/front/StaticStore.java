package com.kaifa.cms.front;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.kaifa.cms.common.AtomicFiles;

/**
 * 静态目录在硬盘上的存放。访客能读到的文件全都在这一个目录里，别处没有：
 * 每个站点一个文件夹，名字就是站点的域名，里面是生成好的页面、上传的图片和附件（upload）、
 * 站点的样式（theme）、前台用的脚本（assets）。文件在站点文件夹里的位置和网址一一对应（见 FrontUrls），
 * 例如 静态目录/域名/xinwen/1.html、静态目录/域名/upload/202612/xxx.png。
 * 这里只管读、写、删、搬文件，不管文件里是什么内容。
 */
@Component
public class StaticStore {

    /** 站点文件夹的名字只能是这个样子（域名，或者还没填域名的老站点用的 site-编号） */
    private static final Pattern SITE_FOLDER = Pattern.compile("[a-z0-9][a-z0-9.-]{0,80}");
    /** 文件夹、文件在站点文件夹里的位置：每一段都以字母或数字开头，所以不可能读写到静态目录外面去 */
    private static final String SEGMENT = "[a-z0-9][a-z0-9._-]{0,80}";
    private static final Pattern FOLDER = Pattern.compile(SEGMENT + "(/" + SEGMENT + "){0,2}");
    private static final Pattern FILE = Pattern.compile(SEGMENT + "(/" + SEGMENT + "){0,3}");

    private final Path root;

    public StaticStore(@Value("${cms.static-dir}") String staticDir) {
        this.root = Path.of(staticDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("无法创建静态目录：" + root, e);
        }
    }

    /** 静态目录在硬盘上的位置 */
    public Path getRoot() {
        return root;
    }

    /** 站点文件夹里的一个文件在硬盘上的位置；名字不合规则或者文件不存在返回 null。发给访客时用 */
    public Path find(String siteFolder, String file) {
        if (!SITE_FOLDER.matcher(siteFolder).matches() || !FILE.matcher(file).matches()) {
            return null;
        }
        Path path = root.resolve(siteFolder).resolve(file);
        return Files.isRegularFile(path) ? path : null;
    }

    /** 读一个文本文件的内容；文件不存在返回 null */
    public String readText(String siteFolder, String file) {
        try {
            return Files.readString(filePath(siteFolder, file), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException("读取文件失败：" + file, e);
        }
    }

    /** 读一个文件的全部内容；文件不存在返回 null */
    public byte[] read(String siteFolder, String file) {
        try {
            return Files.readAllBytes(filePath(siteFolder, file));
        } catch (NoSuchFileException e) {
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException("读取文件失败：" + file, e);
        }
    }

    /**
     * 站点文件夹里某个子文件夹（例如 theme）下面的全部文件，连更里面的文件夹里的也算，
     * 给出的是它们在站点文件夹里的位置（例如 theme/front.css），按名字排好。名字不合规则的文件不算。
     */
    public List<String> listFiles(String siteFolder, String folder) {
        Path siteRoot = siteRoot(siteFolder);
        Path directory = folderPath(siteFolder, folder);
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            return walk.filter(Files::isRegularFile)
                    .map(path -> siteRoot.relativize(path).toString().replace('\\', '/'))
                    .filter(file -> FILE.matcher(file).matches())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("读取文件夹失败：" + folder, e);
        }
    }

    /** 写一个文本文件（页面、样式、脚本） */
    public void writeText(String siteFolder, String file, String text) {
        write(siteFolder, file, text.getBytes(StandardCharsets.UTF_8));
    }

    /** 写一个文件：先写到旁边的临时文件，写完再一下子换上去，访客不会读到写了一半的文件 */
    public void write(String siteFolder, String file, byte[] data) {
        try {
            AtomicFiles.write(filePath(siteFolder, file), data);
        } catch (IOException e) {
            throw new UncheckedIOException("写文件失败：" + file, e);
        }
    }

    /** 写一个大文件：内容一路读一路写，不整个放进内存。也是先写临时文件再换上去 */
    public void write(String siteFolder, String file, InputStream data) {
        try {
            AtomicFiles.write(filePath(siteFolder, file), data);
        } catch (IOException e) {
            throw new UncheckedIOException("写文件失败：" + file, e);
        }
    }

    /** 删一个文件，本来就没有也不算错 */
    public void delete(String siteFolder, String file) {
        try {
            Files.deleteIfExists(filePath(siteFolder, file));
        } catch (IOException e) {
            throw new UncheckedIOException("删除文件失败：" + file, e);
        }
    }

    /** 把站点文件夹里的一个子文件夹连同里面的文件整个删掉，例如一个栏目的 xinwen、一个标签的 tag/3 */
    public void deleteFolder(String siteFolder, String folder) {
        deleteTree(folderPath(siteFolder, folder));
    }

    /** 把一个站点的文件夹整个删掉（站点被删除时用）：页面、上传的文件、样式都在里面，一起没有了 */
    public void deleteSite(String siteFolder) {
        deleteTree(siteRoot(siteFolder));
    }

    /**
     * 站点文件夹改名（还没填域名的老站点填上域名时用）。新名字的文件夹已经有了的话，
     * 把旧文件夹里的文件一个一个搬过去，新文件夹里已经有的同名文件不覆盖。
     */
    public void renameSite(String fromFolder, String toFolder) {
        Path source = siteRoot(fromFolder);
        Path target = siteRoot(toFolder);
        if (!Files.isDirectory(source)) {
            return;
        }
        try {
            if (!Files.exists(target)) {
                Files.move(source, target);
                return;
            }
            try (Stream<Path> walk = Files.walk(source)) {
                for (Path path : walk.filter(Files::isRegularFile).toList()) {
                    Path destination = target.resolve(source.relativize(path));
                    if (!Files.exists(destination)) {
                        Files.createDirectories(destination.getParent());
                        Files.move(path, destination);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("站点的静态文件夹改名失败：" + fromFolder, e);
        }
        deleteTree(source);
    }

    /**
     * 栏目页、标签页的页数变少以后，把多出来的那几页的文件删掉。
     * folder 是这些页所在的文件夹（例如 xinwen），lastPage 是现在的最后一页。
     */
    public void deletePagesAfter(String siteFolder, String folder, int lastPage) {
        Path directory = folderPath(siteFolder, folder);
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.toList()) {
                if (FrontUrls.pageOfFile(file.getFileName().toString()) > lastPage) {
                    Files.deleteIfExists(file);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("清理多余的分页文件失败：" + folder, e);
        }
    }

    private void deleteTree(Path directory) {
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("删除文件夹失败：" + directory, e);
        }
    }

    private Path siteRoot(String siteFolder) {
        if (siteFolder == null || !SITE_FOLDER.matcher(siteFolder).matches()) {
            throw new IllegalArgumentException("站点文件夹名不合规则：" + siteFolder);
        }
        return root.resolve(siteFolder);
    }

    private Path folderPath(String siteFolder, String folder) {
        if (folder == null || !FOLDER.matcher(folder).matches()) {
            throw new IllegalArgumentException("文件夹名不合规则：" + folder);
        }
        return siteRoot(siteFolder).resolve(folder);
    }

    private Path filePath(String siteFolder, String file) {
        if (file == null || !FILE.matcher(file).matches()) {
            throw new IllegalArgumentException("文件名不合规则：" + file);
        }
        return siteRoot(siteFolder).resolve(file);
    }
}
