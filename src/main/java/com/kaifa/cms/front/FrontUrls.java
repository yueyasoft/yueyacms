package com.kaifa.cms.front;

import org.springframework.stereotype.Component;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.tag.Tag;

/**
 * 前台的网址规则，全程序只写在这一个文件里：
 * 首页 /，栏目页 /栏目英文代号/，下级栏目的栏目页 /大栏目英文代号/下级栏目英文代号/，
 * 内容页 /大栏目英文代号/内容编号.html（下级栏目的内容也放在大栏目下），
 * 专题页 /专题栏目英文代号/专题的目录名/（专题栏目里的内容不按编号，按目录名，例如 /zhuanti/hpjy/），标签页 /tag/标签编号/，
 * 栏目页和标签页的第 2 页起是在后面接 index_页码.html，
 * 上传的图片和附件 /upload/年月/文件名，站点的样式 /theme/front.css，前台的脚本 /assets/front/文件名，
 * 浏览量计数 /hit/栏目英文代号/内容编号，访问统计脚本报回来的地址 /stat/hit，站内搜索 /search，
 * 网站地图 /sitemap/index.xml（总目录）和 /sitemap/序号.xml，给搜索引擎看的 /robots.txt。
 * 除了浏览量计数和站内搜索，这些网址打开的都是站点静态文件夹里的文件：网址是什么，文件就放在站点静态文件夹里的什么位置，
 * 以斜杠结尾的网址对应那个文件夹里的 index.html。
 * 以后要换网址的样子，只改这里。
 */
@Component
public class FrontUrls {

    /** 网址里的栏目英文代号，写法和栏目管理里的规则一致 */
    private static final String CODE = "{code:[a-z0-9][a-z0-9-]{0,49}}";
    private static final String ID = "{id:[0-9]{1,18}}";
    /** 第 2 页起的文件名：index_页码.html */
    private static final String PAGE_FILE_START = "index_";
    private static final String PAGE_FILE_END = ".html";
    private static final String PAGE_FILE = PAGE_FILE_START + "{page:[0-9]{1,9}}" + PAGE_FILE_END;
    /** 以斜杠结尾的网址对应的文件 */
    private static final String FOLDER_FILE = "index.html";

    public static final String HOME_PATTERN = "/";
    public static final String CATEGORY_PATTERN = "/" + CODE;
    public static final String CATEGORY_SLASH_PATTERN = "/" + CODE + "/";
    public static final String CATEGORY_PAGE_PATTERN = "/" + CODE + "/" + PAGE_FILE;
    /** 下级栏目：上级栏目的英文代号 + 自己的英文代号 */
    private static final String SUB = "{sub:[a-z0-9][a-z0-9-]{0,49}}";
    public static final String SUB_CATEGORY_PATTERN = "/" + CODE + "/" + SUB;
    public static final String SUB_CATEGORY_SLASH_PATTERN = "/" + CODE + "/" + SUB + "/";
    public static final String SUB_CATEGORY_PAGE_PATTERN = "/" + CODE + "/" + SUB + "/" + PAGE_FILE;
    public static final String CONTENT_PATTERN = "/" + CODE + "/" + ID + ".html";
    public static final String TAG_PATTERN = "/tag/" + ID + "/";
    public static final String TAG_PAGE_PATTERN = "/tag/" + ID + "/" + PAGE_FILE;
    public static final String SEARCH_PATTERN = "/search";
    public static final String HIT_PATTERN = "/hit/" + CODE + "/" + ID;
    /** 网站地图所在的文件夹，地图文件全在它里面，不放在根目录 */
    public static final String SITEMAP_FOLDER = "sitemap";
    /** 网站地图的总目录在地图文件夹里叫什么 */
    public static final String SITEMAP_INDEX_FILE = "index.xml";
    private static final String SITEMAP_INDEX = "index";
    private static final String SITEMAP_END = ".xml";
    public static final String SITEMAP_PATTERN = "/" + SITEMAP_FOLDER + "/{file:(?:" + SITEMAP_INDEX
            + "|[0-9]{1,9})\\" + SITEMAP_END + "}";
    public static final String ROBOTS_PATTERN = "/robots.txt";
    /** 上传的图片和附件：年月文件夹 + 程序随机起的 32 位名字 */
    public static final String UPLOAD_PATTERN = "/upload/{month:[0-9]{6}}/{name:[0-9a-f]{32}\\.[a-z0-9]{1,5}}";
    /** 前台的脚本所在的文件夹 */
    private static final String ASSET_FILE = "{file:[a-z0-9][a-z0-9_-]{0,60}\\.(?:css|js)}";
    /**
     * 站点的样式文件夹：样式、脚本，还有模板用的图片和字体，下面最多再套两层文件夹。
     * 这里只管网址的样子，哪些格式能发出去由 ThemeFiles 定。
     */
    public static final String THEME_PATTERN = "/theme/{file:" + ThemeFiles.SEGMENT + "}";
    public static final String THEME_PATTERN_2 = "/theme/{folder:" + ThemeFiles.SEGMENT + "}/{file:"
            + ThemeFiles.SEGMENT + "}";
    public static final String THEME_PATTERN_3 = "/theme/{folder:" + ThemeFiles.SEGMENT + "}/{inner:"
            + ThemeFiles.SEGMENT + "}/{file:" + ThemeFiles.SEGMENT + "}";
    public static final String ASSET_PATTERN = "/assets/front/" + ASSET_FILE;
    /** 站点的样式文件的网址 */
    public static final String STYLE = "/theme/front.css";
    /** 浏览量脚本的网址 */
    public static final String VIEWS_SCRIPT = "/assets/front/views.js";
    /** 访问统计脚本的网址，程序生成页面时自动加在每一页最后 */
    public static final String STAT_SCRIPT = "/assets/front/stat.js";
    /** 访问统计脚本报回来的地址 */
    public static final String STAT_HIT = "/stat/hit";

    /** 站内搜索的网址，搜索词用参数 q 带上 */
    public String search() {
        return SEARCH_PATTERN;
    }

    /** 网站地图总目录的网址，里面列着各个地图文件 */
    public String sitemapIndex() {
        return "/" + SITEMAP_FOLDER + "/" + SITEMAP_INDEX + SITEMAP_END;
    }

    /** 第几个地图文件的网址，序号从 1 开始 */
    public String sitemapFile(int number) {
        return "/" + SITEMAP_FOLDER + "/" + number + SITEMAP_END;
    }

    public String robots() {
        return ROBOTS_PATTERN;
    }

    public String home() {
        return "/";
    }

    /** 栏目页。path 是栏目在网址里的路径：大栏目是英文代号，下级栏目是"大栏目代号/下级栏目代号"（category.path） */
    public String category(String path) {
        return "/" + path + "/";
    }

    /** 栏目页，大栏目、下级栏目都能用 */
    public String category(Category category) {
        return category(category.getPath());
    }

    /** 一条内容的页面：专题内容（有目录名）是专题页，别的是内容页 */
    public String content(Content content) {
        if (content.getFolder() != null) {
            return specialOf(content.getContentFolder(), content.getFolder());
        }
        return contentOf(content.getContentFolder(), content.getId());
    }

    /** 专题页。folder 是专题栏目的英文代号，name 是这个专题的目录名 */
    public String specialOf(String folder, String name) {
        return "/" + folder + "/" + name + "/";
    }

    /** 内容页。folder 是内容页所在的文件夹，也就是大栏目的英文代号（category.contentFolder） */
    public String contentOf(String folder, long id) {
        return "/" + folder + "/" + id + ".html";
    }

    /** 标签页：列出打了这个标签的内容 */
    public String tag(Tag tag) {
        return tagOf(tag.getId());
    }

    public String tagOf(long tagId) {
        return "/tag/" + tagId + "/";
    }

    /**
     * 栏目页、标签页的第几页的网址。firstPageUrl 是第 1 页的网址（以斜杠结尾）；
     * 第 1 页就是它本身，第 2 页起在后面接 index_页码.html。
     */
    public String paged(String firstPageUrl, int page) {
        return page <= 1 ? firstPageUrl : firstPageUrl + PAGE_FILE_START + page + PAGE_FILE_END;
    }

    /** 浏览量脚本的网址，内容页里用 */
    public String viewsScript() {
        return VIEWS_SCRIPT;
    }

    /** 浏览量的计数地址，内容页里的脚本会访问它 */
    public String hit(Content content) {
        return "/hit/" + content.getCategoryCode() + "/" + content.getId();
    }

    /** 网址对应的静态文件在站点静态文件夹里的位置，例如 /xinwen/ 对应 xinwen/index.html */
    public static String fileOf(String url) {
        String file = url.endsWith("/") ? url + FOLDER_FILE : url;
        return file.substring(1);
    }

    /** 这个文件名是不是某一页的文件（index_页码.html），是就返回页码，不是返回 0 */
    public static int pageOfFile(String fileName) {
        if (!fileName.startsWith(PAGE_FILE_START) || !fileName.endsWith(PAGE_FILE_END)) {
            return 0;
        }
        String number = fileName.substring(PAGE_FILE_START.length(), fileName.length() - PAGE_FILE_END.length());
        return number.matches("[0-9]{1,9}") ? Integer.parseInt(number) : 0;
    }
}
