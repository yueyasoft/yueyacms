package com.kaifa.cms.template;

import java.io.IOException;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.front.SiteAssets;

import freemarker.core.ParseException;
import freemarker.template.Configuration;

/**
 * 在线修改模板文件和站点的样式：读出来、保存（页面模板保存前先检查写法）、删除。
 * 动哪个文件由调用的地方按栏目或站点算好传进来。
 */
@Service
public class TemplateService {

    /**
     * 改模板需要有哪个菜单的权限：模板管理。
     * 能改模板的人实际上能读到程序内部的东西，所以单独一个菜单，不跟着"栏目管理"走，只勾给信得过的人。
     */
    public static final String REQUIRED_MENU = "template";
    /** 一个模板文件最多多少个字 */
    private static final int CONTENT_MAX_LENGTH = 500_000;

    private final SiteTemplateStore store;
    private final SiteAssets siteAssets;
    private final Configuration freemarker;

    public TemplateService(SiteTemplateStore store, SiteAssets siteAssets, Configuration freemarker) {
        this.store = store;
        this.siteAssets = siteAssets;
        this.freemarker = freemarker;
    }

    public String read(String file) {
        return store.read(file);
    }

    /** 保存一个模板文件。页面模板保存前先检查写法，有错就不保存，网站上正在用的那一份不受影响 */
    public void save(String file, String content) {
        String text = checkedText(content);
        checkSyntax(text);
        store.write(file, text);
        // 页面引擎会把读过的模板记在内存里，改了文件要让它忘掉，下次生成页面才用新的
        freemarker.clearTemplateCache();
    }

    /** 只检查不保存：内容太长、写法有错都报错（导入栏目包时先把包里的模板都查一遍，有错一个都不写） */
    public void check(String content) {
        checkSyntax(checkedText(content));
    }

    /** 删除一个模板文件（用户自己建的公用模板、没有栏目在用的栏目模板），并让页面引擎忘掉它，不然引用它的页面还能照着内存里的那一份生成 */
    public void delete(String file) {
        store.delete(file);
        freemarker.clearTemplateCache();
    }

    /** 模板文件改名，并让页面引擎忘掉旧名字的那一份 */
    public void rename(String from, String to) {
        store.rename(from, to);
        freemarker.clearTemplateCache();
    }

    /** 站点的样式文件显示给人看的位置：站点文件夹/theme/front.css。prefix 是站点的前缀（域名） */
    public String styleFile(String prefix) {
        return prefix + "/" + siteAssets.styleFile();
    }

    public String readStyle(String prefix) {
        return siteAssets.readStyle(prefix);
    }

    /** 保存站点的样式。样式是访客直接读的文件，保存后网站上马上生效 */
    public void saveStyle(String prefix, String content) {
        siteAssets.writeStyle(prefix, checkedText(content));
    }

    /** 整理并检查提交上来的文件内容 */
    private String checkedText(String content) {
        // 浏览器提交大段文字时会把换行换成"回车+换行"，这里统一换回只有换行，免得每保存一次整个文件都变样
        String text = content == null ? "" : content.replace("\r\n", "\n");
        if (text.length() > CONTENT_MAX_LENGTH) {
            throw new BusinessException("文件内容太长了，最多 " + CONTENT_MAX_LENGTH + " 个字");
        }
        return text;
    }

    /**
     * 检查页面模板的写法：先存成一个临时名字的文件，让页面引擎读一遍，读不通就是写法有错。
     * 只能查出写法上的错（比如标签没写完整），用了不存在的变量这类错要到打开页面时才知道。
     */
    private void checkSyntax(String content) {
        String checkFile = "check-" + UUID.randomUUID().toString().replace("-", "") + ".ftlh";
        store.write(checkFile, content);
        try {
            freemarker.getTemplate(checkFile);
        } catch (ParseException e) {
            throw new BusinessException("模板第 " + e.getLineNumber() + " 行第 " + e.getColumnNumber()
                    + " 列的写法有错，没有保存。页面引擎给的原因（英文）：" + e.getEditorMessage());
        } catch (IOException e) {
            throw new BusinessException("检查模板的写法时出错，没有保存：" + e.getMessage());
        } finally {
            store.delete(checkFile);
            try {
                freemarker.removeTemplateFromCache(checkFile);
            } catch (IOException e) {
                // 临时文件已经删了，内存里的那一份清不掉也不影响什么
            }
        }
    }
}
