package com.kaifa.cms.front;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.view.ViewCounter;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 浏览量的计数地址。内容页打开后，页面里的一小段脚本会来访问它一次：给这条内容的浏览量加 1，并拿回最新的数字显示在页面上。
 * 单独做成一个地址，是因为以后内容页会生成成不经过程序的静态文件，只有靠脚本才能计数。
 */
@RestController
public class FrontHitController {

    /** 栏目在内存里记多久。后台改了栏目，最迟这么久以后计数这边就用上新的 */
    private static final Duration CATEGORY_CACHE_TIME = Duration.ofSeconds(10);

    private final CurrentSite currentSite;
    private final CategoryService categoryService;
    private final ViewCounter viewCounter;
    /** 站点编号 → 它的全部栏目。每打开一次内容页都要来计数，栏目记在内存里几秒钟，不用每次查数据库 */
    private final Cache<Integer, List<Category>> categories = Caffeine.newBuilder()
            .expireAfterWrite(CATEGORY_CACHE_TIME)
            .build();

    public FrontHitController(CurrentSite currentSite, CategoryService categoryService, ViewCounter viewCounter) {
        this.currentSite = currentSite;
        this.categoryService = categoryService;
        this.viewCounter = viewCounter;
    }

    /** 返回 {"views": 最新的浏览量}。栏目不存在、内容不存在或没发布，都当作不存在 */
    @PostMapping(FrontUrls.HIT_PATTERN)
    public Map<String, Long> hit(@PathVariable String code, @PathVariable long id) {
        Category category = categories.get(currentSite.getId(), categoryService::frontFlat).stream()
                .filter(item -> item.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        long views = viewCounter.hit(category, id);
        if (views < 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return Map.of("views", views);
    }
}
