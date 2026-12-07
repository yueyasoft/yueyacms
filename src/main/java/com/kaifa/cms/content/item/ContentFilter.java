package com.kaifa.cms.content.item;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.common.StringUtils;

/**
 * 后台内容列表上的搜索和筛选条件：标题或副标题里的字、状态、记号（置顶、推荐、头条）。
 * 三项都可以不填，不填的那一项不参与筛选。页面提交的参数名就是这里的三个属性名。
 */
public class ContentFilter {

    /** 标题或副标题里要包含的字，没填是 null */
    private String keyword;
    /** 状态（Content 里的三个状态数字），没选是 null */
    private Integer status;
    /** 记号的代号（见 ContentMark），没选是 null */
    private String mark;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    public Integer getStatus() {
        return status;
    }

    /** 不认识的状态数字当作没选。选"在回收站"就是看回收站；什么都没选时列表里不含回收站里的 */
    public void setStatus(Integer status) {
        boolean known = status != null && (status == Content.STATUS_DRAFT || status == Content.STATUS_PUBLISHED
                || status == Content.STATUS_OFFLINE || status == Content.STATUS_PENDING
                || status == Content.STATUS_DELETED);
        this.status = known ? status : null;
    }

    public String getMark() {
        return mark;
    }

    /** 不认识的代号当作没选 */
    public void setMark(String mark) {
        this.mark = ContentMark.of(mark) == null ? null : mark;
    }

    /** 现在看的是不是回收站 */
    public boolean isRecycleBin() {
        return status != null && status == Content.STATUS_DELETED;
    }

    /** 一项条件都没有 */
    public boolean isEmpty() {
        return keyword == null && status == null && mark == null;
    }

    /**
     * 查数据库用：标题的匹配写法。用户填的百分号、下划线在数据库的模糊匹配里有特殊含义，
     * 这里在前面加上反斜杠，让它们只当普通的字。没填关键字返回 null。
     */
    public String getKeywordPattern() {
        return StringUtils.likePattern(keyword);
    }

    /** 查数据库用：选中的记号在数据表里对应的字段，没选返回 null */
    public String getMarkColumn() {
        ContentMark selected = ContentMark.of(mark);
        return selected == null ? null : selected.getColumn();
    }

    /** 拼在网址问号后面的写法，比如 keyword=abc&status=1；一项条件都没有时是空的。翻页时用它把条件带到下一页 */
    public String getQuery() {
        List<String> parts = new ArrayList<>();
        if (keyword != null) {
            parts.add("keyword=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8));
        }
        if (status != null) {
            parts.add("status=" + status);
        }
        if (mark != null) {
            parts.add("mark=" + mark);
        }
        return String.join("&", parts);
    }

    /** 做完操作跳回列表时，把条件带回去 */
    public void addTo(RedirectAttributes redirect) {
        if (keyword != null) {
            redirect.addAttribute("keyword", keyword);
        }
        if (status != null) {
            redirect.addAttribute("status", status);
        }
        if (mark != null) {
            redirect.addAttribute("mark", mark);
        }
    }
}
