package com.kaifa.cms.front;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 站点的样式文件夹（静态文件夹里的 theme）里能放什么文件。规则只写在这一处，三个地方都用它：
 * 发给访客的时候、后台"样式文件"页面上传图片、字体的时候、导出导入站点模板包的时候。
 * 样式文件夹里放的是模板要用的东西：样式、脚本、图片（logo、横幅、图标）、字体。
 */
public final class ThemeFiles {

    /** 样式文件夹在站点静态文件夹里的名字 */
    public static final String FOLDER = "theme";
    /** 图片和字体：后台能上传的就是这些 */
    public static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "ico");
    public static final Set<String> FONT_EXTENSIONS = Set.of("woff", "woff2", "ttf");
    /** 样式和脚本：在后台的"站点样式"里改，或者自己放进文件夹，不走上传 */
    private static final Set<String> CODE_EXTENSIONS = Set.of("css", "js");

    /** 文件夹名、文件名的每一段：小写字母或数字开头，只含小写字母、数字、点、下划线、短横线 */
    public static final String SEGMENT = "[a-z0-9][a-z0-9._-]{0,80}";
    /** 文件在站点静态文件夹里的位置：theme/ 下面最多再套两层文件夹 */
    private static final Pattern FILE = Pattern.compile(FOLDER + "(/" + SEGMENT + "){1,3}");
    private static final Pattern NAME = Pattern.compile(SEGMENT);

    private ThemeFiles() {
    }

    /** 这个文件算不算样式文件夹里能放的文件。file 是它在站点静态文件夹里的位置，例如 theme/img/logo.png */
    public static boolean accepts(String file) {
        if (file == null || !FILE.matcher(file).matches() || file.contains("..")) {
            return false;
        }
        String extension = extension(file);
        return IMAGE_EXTENSIONS.contains(extension) || FONT_EXTENSIONS.contains(extension)
                || CODE_EXTENSIONS.contains(extension);
    }

    /** 这个名字能不能当后台上传的图片、字体的文件名（不带文件夹），例如 logo.png */
    public static boolean acceptsUploadName(String name) {
        if (name == null || !NAME.matcher(name).matches() || name.contains("..")) {
            return false;
        }
        String extension = extension(name);
        return IMAGE_EXTENSIONS.contains(extension) || FONT_EXTENSIONS.contains(extension);
    }

    /** 是不是图片（后台列表里要不要显示小图） */
    public static boolean isImage(String file) {
        return IMAGE_EXTENSIONS.contains(extension(file));
    }

    /** 扩展名，小写，不带点；没有扩展名返回空字符串 */
    public static String extension(String file) {
        int dot = file.lastIndexOf('.');
        return dot < 0 ? "" : file.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
