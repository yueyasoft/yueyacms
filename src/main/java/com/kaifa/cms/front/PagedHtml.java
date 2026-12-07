package com.kaifa.cms.front;

/**
 * 分页的页面（栏目页、标签页）拼好的一页：网页文字，加上一共有多少页。
 */
public record PagedHtml(String html, int totalPages) {
}
