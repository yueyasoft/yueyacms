package com.kaifa.cms.front;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;

/**
 * 把一个模板和要显示的数据拼成一整页网页文字。生成静态页面和后台预览都用它，
 * 不依赖"有人正在访问"，所以可以在后台任务里用。
 * 拼好的每一页最后都自动加上访问统计的脚本（加在 &lt;/body&gt; 前面），模板里不用写；
 * 后台预览里也有，但报回来的是后台的网址，程序不记。
 */
@Component
public class PageRenderer {

    /** 页面引擎给的出错原因最多留多少个字，太长的截掉 */
    private static final int REASON_MAX_LENGTH = 300;

    private final Configuration freemarker;
    /** 模板里用 rc.contextPath 取网站根路径，这里给它准备好 */
    private final Map<String, String> requestContext;
    /** 加在每一页最后的访问统计脚本 */
    private final String statScript;

    public PageRenderer(Configuration freemarker, @Value("${server.servlet.context-path:}") String contextPath) {
        this.freemarker = freemarker;
        this.requestContext = Map.of("contextPath", contextPath);
        this.statScript = "<script src=\"" + contextPath + FrontUrls.STAT_SCRIPT + "\" data-url=\"" + contextPath
                + FrontUrls.STAT_HIT + "\" defer></script>\n";
    }

    /** 模板里的 rc */
    public Map<String, String> requestContext() {
        return requestContext;
    }

    /** templateFile 是模板文件名（带 .ftlh），model 是模板里能用的东西。模板出错时报 PageRenderException */
    public String render(String templateFile, Map<String, Object> model) {
        StringWriter out = new StringWriter();
        try {
            freemarker.getTemplate(templateFile).process(model, out);
        } catch (ParseException e) {
            throw new PageRenderException("模板 " + templateFile + " 第 " + e.getLineNumber() + " 行的写法有错。"
                    + reason(e.getEditorMessage()));
        } catch (TemplateException e) {
            throw new PageRenderException("模板 " + nameOf(e, templateFile) + lineOf(e) + "出错。"
                    + reason(e.getMessageWithoutStackTop()));
        } catch (IOException e) {
            throw new PageRenderException("读取模板 " + templateFile + " 失败：" + e.getMessage());
        }
        return withStatScript(out.toString());
    }

    /** 在最后一个 </body> 前面加上访问统计脚本；页面里没有 </body> 就接在最后 */
    private String withStatScript(String html) {
        int end = html.toLowerCase(Locale.ROOT).lastIndexOf("</body>");
        return end < 0 ? html + statScript : html.substring(0, end) + statScript + html.substring(end);
    }

    /** 出错的地方可能在被引用的另一个模板里（比如公共外框），尽量说出是哪个文件 */
    private String nameOf(TemplateException e, String templateFile) {
        return e.getTemplateSourceName() == null ? templateFile : e.getTemplateSourceName();
    }

    private String lineOf(TemplateException e) {
        return e.getLineNumber() == null ? " " : " 第 " + e.getLineNumber() + " 行";
    }

    private String reason(String text) {
        String oneLine = text == null ? "" : text.replaceAll("\\s+", " ").trim();
        if (oneLine.length() > REASON_MAX_LENGTH) {
            oneLine = oneLine.substring(0, REASON_MAX_LENGTH) + "……";
        }
        return "页面引擎给的原因（英文）：" + oneLine;
    }
}
