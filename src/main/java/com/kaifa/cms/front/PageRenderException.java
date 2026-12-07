package com.kaifa.cms.front;

/**
 * 模板出错，页面拼不出来。里面的话是给后台的人看的，说清是哪个模板第几行。
 */
public class PageRenderException extends RuntimeException {

    public PageRenderException(String message) {
        super(message);
    }
}
