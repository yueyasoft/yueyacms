package com.kaifa.cms.common;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/**
 * 过滤带排版的文字（HTML）：只留下排版用的标签和样式，脚本等危险内容一律去掉。
 * 所有由用户填写、之后要原样显示在网页上的排版内容，保存前都要过这里。
 */
public final class HtmlSanitizer {

    /** 只用来判断链接是不是站内相对地址，不会出现在结果里 */
    private static final String BASE_URI = "http://localhost/";

    /** 允许保留的样式名 */
    private static final Set<String> ALLOWED_STYLES = Set.of("color", "background-color", "font-size",
            "font-family", "text-align", "line-height", "padding-left", "text-indent", "width", "height");
    /** 样式的值只能是文字、数字和少量符号 */
    private static final Pattern STYLE_VALUE = Pattern.compile("[\\p{L}\\p{N}\\s#%.,()'\"-]{1,100}");

    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("hr", "s")
            .addAttributes(":all", "style")
            .addAttributes("a", "target")
            .addAttributes("code", "class")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer")
            .preserveRelativeLinks(true);

    private HtmlSanitizer() {
    }

    /**
     * 返回过滤后的内容；传入空内容返回空字符串。
     * 不带排版标记的纯文字（比如以前用普通文本框写的正文）会按行变成段落，
     * 所以结果只要不是空的，就一定是带排版标记的内容，重复过滤结果不变。
     */
    public static String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String source = html.strip();
        if (!source.startsWith("<")) {
            source = plainTextToHtml(source);
        }
        String result = cleanHtml(source);
        if (!result.isEmpty() && !result.startsWith("<")) {
            result = "<p>" + result + "</p>";
        }
        return result;
    }

    /** 纯文字按换行拆成段落，其中的特殊符号转成安全写法，显示出来还是原来的字 */
    private static String plainTextToHtml(String text) {
        StringBuilder result = new StringBuilder();
        for (String line : text.split("\\r?\\n")) {
            String escaped = line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            result.append("<p>").append(escaped.isBlank() ? "<br>" : escaped).append("</p>");
        }
        return result.toString();
    }

    private static String cleanHtml(String html) {
        Document dirty = Jsoup.parseBodyFragment(html, BASE_URI);
        Document clean = new Cleaner(SAFELIST).clean(dirty);
        for (Element element : clean.select("[style]")) {
            String style = cleanStyle(element.attr("style"));
            if (style.isEmpty()) {
                element.removeAttr("style");
            } else {
                element.attr("style", style);
            }
        }
        clean.outputSettings().prettyPrint(false);
        return clean.body().html().strip();
    }

    /** 逐条检查样式，只留下允许的样式名和安全的值 */
    private static String cleanStyle(String style) {
        StringBuilder result = new StringBuilder();
        for (String declaration : style.split(";")) {
            int colon = declaration.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            String name = declaration.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = declaration.substring(colon + 1).trim();
            String lowerValue = value.toLowerCase(Locale.ROOT);
            if (ALLOWED_STYLES.contains(name) && STYLE_VALUE.matcher(value).matches()
                    && !lowerValue.contains("url(") && !lowerValue.contains("expression")) {
                result.append(name).append(": ").append(value).append("; ");
            }
        }
        return result.toString().trim();
    }
}
