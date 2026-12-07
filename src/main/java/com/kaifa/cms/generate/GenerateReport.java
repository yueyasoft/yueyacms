package com.kaifa.cms.generate;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 一次生成的情况：一共要生成多少页、已经生成了多少页、正在做哪一步、哪些页面出了错。
 * 生成在后台任务里做，页面上同时在看进度，所以这里的数字都能被两边同时读写。
 */
public class GenerateReport {

    /** 出错的页面最多记下多少条原因，再多的只计数 */
    private static final int MAX_ERRORS_KEPT = 20;

    private final AtomicInteger total = new AtomicInteger();
    private final AtomicInteger pages = new AtomicInteger();
    private final AtomicInteger errorCount = new AtomicInteger();
    private final List<String> errors = new CopyOnWriteArrayList<>();
    private volatile String stage = "";

    /** 开始前估出来一共要生成多少页，给进度条用 */
    public void setTotal(long total) {
        this.total.set((int) Math.min(total, Integer.MAX_VALUE));
    }

    /** 正在做哪一步，例如"栏目：新闻" */
    public void setStage(String stage) {
        this.stage = stage;
    }

    /** 写好了一个文件（一个页面，或者一个地图文件） */
    public void wrote() {
        int done = pages.incrementAndGet();
        // 估的总数可能偏小（比如标签页有好几页），不让"已生成"超过"一共"
        total.accumulateAndGet(done, Math::max);
    }

    /** 一个页面没生成出来。what 是哪个页面（网址），reason 是原因 */
    public void failed(String what, String reason) {
        if (errorCount.incrementAndGet() <= MAX_ERRORS_KEPT) {
            errors.add(what.isEmpty() ? reason : what + "：" + reason);
        }
    }

    public int getTotal() {
        return total.get();
    }

    public int getPages() {
        return pages.get();
    }

    public int getErrorCount() {
        return errorCount.get();
    }

    public List<String> getErrors() {
        return errors;
    }

    public String getStage() {
        return stage;
    }

    public boolean hasErrors() {
        return errorCount.get() > 0;
    }

    /** 给保存内容以后的提示用：有几个页面没生成出来，第一个的原因是什么 */
    public String errorSummary() {
        return "有 " + errorCount.get() + " 个页面没有生成出来，网站上这些页面还是原来的样子。" + errors.get(0);
    }
}
