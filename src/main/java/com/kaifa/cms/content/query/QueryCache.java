package com.kaifa.cms.content.query;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.kaifa.cms.content.item.Content;

/**
 * 整批生成页面时，模板里"调用内容"（contentList）的结果在这一次生成里共用：
 * 条件一样的调用（同样的栏目、排法、条数、记号、标签）每一页的结果都一样，查一次，后面的页面直接拿；
 * 随机取的，把栏目里符合条件的已发布内容编号读进内存一次，每页在内存里挑。
 * 只活在一次整批生成里（见 FrontPages.openForBatch），生成完就扔掉，不会把旧结果留到下次。
 * 几个生成线程同时用。这里没有公开的方法，模板里拿到它也做不了什么。
 */
public class QueryCache {

    /** 放进页面数据里的名字，ContentListDirective 凭它取 */
    public static final String MODEL_KEY = "contentListCache";

    /** 条件 → 取到的内容（不排除任何一条，比要的多取一条，见 ContentQueryService.list） */
    private final Map<String, List<Content>> lists = new ConcurrentHashMap<>();
    /** 条件 → 随机取内容用的编号表 */
    private final Map<String, IdPool> pools = new ConcurrentHashMap<>();

    List<Content> list(String key, Function<String, List<Content>> loader) {
        return lists.computeIfAbsent(key, loader);
    }

    IdPool pool(String key, Function<String, IdPool> loader) {
        return pools.computeIfAbsent(key, loader);
    }
}
