package com.kaifa.cms.generate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

/**
 * 整批生成（首页、栏目页、内容页、标签页、404 页面、网站地图）放在后台任务里做：点了按钮马上回到页面，页面上隔一会儿来问一次进度。
 * 同一时间只做一个任务，上一个没做完时不接新的。只记着正在做的或者最后做完的那一个任务的情况，程序重启后就没有了。
 */
@Service
public class GenerateJobs {

    private static final Logger LOGGER = LoggerFactory.getLogger(GenerateJobs.class);

    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "generate-static");
        // 程序要关的时候不用等它做完
        thread.setDaemon(true);
        return thread;
    });
    /** 正在做的或者最后做完的那个任务；还没做过任何任务时是 null */
    private volatile Job current;

    /**
     * 开始一个任务。name 是显示给人看的任务名称，work 是要做的事，做的过程中把进度记进给它的 GenerateReport。
     * 上一个任务还没做完时不开始，返回 false。
     */
    public synchronized boolean start(String name, Consumer<GenerateReport> work) {
        if (current != null && !current.finished) {
            return false;
        }
        Job job = new Job(name);
        current = job;
        worker.execute(() -> run(job, work));
        return true;
    }

    /**
     * 现在的情况，给页面显示用：exists 有没有任务、running 是不是还在做、name 任务名称、stage 正在做哪一步、
     * pages 已生成多少页、total 一共多少页、seconds 用了多少秒、
     * errorCount 多少个页面出错、errors 出错的原因（最多前 20 条）。
     */
    public Map<String, Object> status() {
        Job job = current;
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("exists", job != null);
        if (job == null) {
            return status;
        }
        GenerateReport report = job.report;
        long end = job.finished ? job.finishedAt : System.currentTimeMillis();
        status.put("running", !job.finished);
        status.put("name", job.name);
        status.put("stage", report.getStage());
        status.put("pages", report.getPages());
        status.put("total", report.getTotal());
        status.put("seconds", (end - job.startedAt) / 1000);
        status.put("errorCount", report.getErrorCount());
        status.put("errors", report.getErrors());
        return status;
    }

    @PreDestroy
    public void stop() {
        worker.shutdownNow();
    }

    private void run(Job job, Consumer<GenerateReport> work) {
        try {
            work.accept(job.report);
        } catch (RuntimeException e) {
            LOGGER.error("生成静态页面的任务出错：{}", job.name, e);
            job.report.failed("", "任务中断了，程序出错：" + e.getMessage());
        } finally {
            job.finishedAt = System.currentTimeMillis();
            job.finished = true;
        }
    }

    /** 一个任务 */
    private static final class Job {
        private final String name;
        private final long startedAt = System.currentTimeMillis();
        private final GenerateReport report = new GenerateReport();
        private volatile long finishedAt;
        private volatile boolean finished;

        private Job(String name) {
            this.name = name;
        }
    }
}
