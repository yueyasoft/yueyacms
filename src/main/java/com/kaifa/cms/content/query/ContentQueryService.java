package com.kaifa.cms.content.query;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.SiteTables;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentFilter;
import com.kaifa.cms.content.item.ContentRef;
import com.kaifa.cms.content.item.ContentService;

/**
 * 模板里"调用内容"的实现：按条件找出一批已发布的内容。
 * 先在各栏目自己的数据表里找出是第几号，再把内容取出来。
 * <p>
 * 最新、浏览量最多：每个栏目各取前几条（走索引，只读前几条），几个栏目的合起来再排一次取前几条。
 * 随机：每次调用都独立地抽。不让数据库对整个栏目做随机排序（内容多了会很慢），
 * 而是随机挑一个编号，取它后面最近的那一条，一条一条地抽，每次都是按编号直接定位。
 * 按标签找：标签下的内容本来就是一小部分，直接在这一小部分里排。
 * 按词找（专题页用）：标签或关键词里有指定的词的，逐个栏目查出来合到一起排。
 * <p>
 * 整批生成时（带着 QueryCache）：条件一样的调用共用一次的结果；随机取的改成把编号读进内存一次，每页在内存里挑。
 */
@Service
public class ContentQueryService {

    /** 随机抽的时候，最多试"要取的条数 × 这个倍数"次（会抽到重复的、被排除的，要多试几次） */
    private static final int RANDOM_ATTEMPT_FACTOR = 5;
    private static final Comparator<ContentRef> LATEST_FIRST = Comparator
            .comparing(ContentRef::getPublishAt, Comparator.reverseOrder())
            .thenComparing(ContentRef::getContentId, Comparator.reverseOrder());
    private static final Comparator<ContentRef> HOTTEST_FIRST = Comparator
            .comparing(ContentRef::getViews, Comparator.reverseOrder())
            .thenComparing(ContentRef::getContentId, Comparator.reverseOrder());

    private final ContentQueryMapper queryMapper;
    private final ContentService contentService;
    private final SiteTables siteTables;

    public ContentQueryService(ContentQueryMapper queryMapper, ContentService contentService,
            SiteTables siteTables) {
        this.queryMapper = queryMapper;
        this.contentService = contentService;
        this.siteTables = siteTables;
    }

    /** 按条件取一批已发布的内容。取不到那么多条就有多少给多少。query 里的栏目要是同一个站点的 */
    public List<Content> list(ContentQuery query) {
        if (query.getCategories().isEmpty()) {
            return List.of();
        }
        List<ContentRef> refs;
        if (query.getWords() != null) {
            refs = byWords(query);
        } else if (query.getTagIds() != null) {
            refs = byTags(query);
        } else if (query.getOrder() == ContentOrder.RANDOM) {
            refs = random(query);
        } else {
            refs = top(query);
        }
        return contentService.byRefs(refs, query.getCategories());
    }

    /**
     * 和 list 一样，只是整批生成时条件一样的调用共用 cache 里的结果（见 QueryCache）。cache 是 null 时就是 list。
     * 共用的结果不带"排除当前这条"：多取一条存着，每次用时去掉要排除的那条再取够条数，和直接排除着查出来的一样。
     * 随机取的（不按标签、关键词）在 cache 里的编号表里挑；按关键词找的、按标签随机取的，照旧每次查。
     * 按 sameTags 找的结果每页都不一样，调用的地方不要带 cache
     */
    public List<Content> list(ContentQuery query, QueryCache cache) {
        if (cache == null || query.getCategories().isEmpty() || query.getWords() != null) {
            return list(query);
        }
        if (query.getOrder() == ContentOrder.RANDOM) {
            if (query.getTagIds() != null) {
                return list(query);
            }
            IdPool pool = cache.pool(poolKey(query), key -> loadPool(query));
            List<ContentRef> refs = pool.pick(query.getCount(), query.getExcludeCategoryId(),
                    query.getExcludeContentId(), ThreadLocalRandom.current());
            return contentService.byRefs(refs, query.getCategories());
        }
        List<Content> shared = cache.list(listKey(query), key -> list(query.sharedCopy(query.getCount() + 1)));
        List<Content> result = new ArrayList<>(query.getCount());
        for (Content content : shared) {
            if (result.size() == query.getCount()) {
                break;
            }
            boolean excluded = query.getExcludeCategoryId() != null
                    && query.getExcludeCategoryId().equals(content.getCategoryId())
                    && query.getExcludeContentId().equals(content.getId());
            if (!excluded) {
                result.add(content);
            }
        }
        return result;
    }

    /** 共用结果的条件：栏目、排法、条数、四个记号、标签，这几样一样结果就一样 */
    private String listKey(ContentQuery query) {
        return "list:" + categoryIds(query) + "|" + query.getOrder().getCode() + "|" + query.getCount() + "|"
                + flags(query) + "|" + query.getTagIds();
    }

    /** 随机编号表的条件：栏目、四个记号 */
    private String poolKey(ContentQuery query) {
        return "pool:" + categoryIds(query) + "|" + flags(query);
    }

    private String categoryIds(ContentQuery query) {
        return query.getCategories().stream().map(category -> String.valueOf(category.getId())).toList().toString();
    }

    private String flags(ContentQuery query) {
        return query.isCoverOnly() + "," + query.isRecommendOnly() + "," + query.isHeadlineOnly() + ","
                + query.isTopOnly();
    }

    /** 把几个栏目里符合条件的已发布内容编号都读进来 */
    private IdPool loadPool(ContentQuery query) {
        List<Integer> categoryIds = new ArrayList<>();
        List<Long> contentIds = new ArrayList<>();
        for (Category category : query.getCategories()) {
            for (Long id : queryMapper.findPublishedIds(category.getTableName(), category.getId(), query)) {
                categoryIds.add(category.getId());
                contentIds.add(id);
            }
        }
        return new IdPool(categoryIds.stream().mapToInt(Integer::intValue).toArray(),
                contentIds.stream().mapToLong(Long::longValue).toArray());
    }

    /**
     * 前台站内搜索：在指定的几个栏目里找标题含有 keyword 的已发布内容，新发布的在前，取其中一页。
     * keyword 是空的、或者一个栏目都没有，结果就是空的。
     */
    public PageResult<Content> searchByTitle(List<Category> categories, String keyword, int page, int pageSize) {
        return search(categories, keyword, null, page, pageSize);
    }

    /**
     * 后台全站内容：几个栏目的内容合在一起，按 filter 筛——填了搜索词就找标题或副标题含有它的，再按状态、记号筛
     * （没选状态时不含回收站里的）；不管发没发布，新发布的在前，取其中一页。什么条件都没填就是全部内容。
     */
    public PageResult<Content> searchAll(List<Category> categories, ContentFilter filter, int page, int pageSize) {
        return search(categories, filter.getKeyword(), filter, page, pageSize);
    }

    /** filter 是 null 时是前台搜索（只要已发布的，必须有搜索词），见 ContentQueryMapper.TITLE_MATCHES */
    private PageResult<Content> search(List<Category> categories, String keyword, ContentFilter filter,
            int page, int pageSize) {
        boolean noKeyword = keyword == null || keyword.isBlank();
        if (categories.isEmpty() || (filter == null && noKeyword)) {
            return new PageResult<>(List.of(), 1, pageSize, 0);
        }
        String pattern = StringUtils.likePattern(keyword);
        long total = queryMapper.countByTitle(categories, pattern, filter);
        int validPage = PageResult.clampPage(page, pageSize, total);
        List<ContentRef> refs = queryMapper.findByTitle(categories, pattern, filter,
                PageResult.offset(validPage, pageSize), pageSize);
        List<Content> items = filter == null ? contentService.byRefs(refs, categories)
                : contentService.byRefsAnyStatus(refs, categories);
        return new PageResult<>(items, validPage, pageSize, total);
    }

    private List<ContentRef> byWords(ContentQuery query) {
        if (query.getWords().isEmpty()) {
            return List.of();
        }
        String relation = siteTables.tagRelation(query.getCategories().get(0).getSiteId());
        return queryMapper.findByWords(relation, query, query.getCategories(), query.getOrder().getCode(),
                query.getCount());
    }

    private List<ContentRef> byTags(ContentQuery query) {
        if (query.getTagIds().isEmpty()) {
            return List.of();
        }
        String relation = siteTables.tagRelation(query.getCategories().get(0).getSiteId());
        return queryMapper.findByTags(relation, query, query.getCategories(), query.getOrder().getCode(),
                query.getCount());
    }

    /** 最新或浏览量最多：每个栏目各取前 count 条，合起来再排一次，取前 count 条 */
    private List<ContentRef> top(ContentQuery query) {
        boolean hottest = query.getOrder() == ContentOrder.HOT;
        List<ContentRef> merged = new ArrayList<>();
        for (Category category : query.getCategories()) {
            Long excludeId = query.excludeIdIn(category.getId());
            merged.addAll(hottest
                    ? queryMapper.findHottest(category.getTableName(), category.getId(), query, excludeId,
                            query.getCount())
                    : queryMapper.findLatest(category.getTableName(), category.getId(), query, excludeId,
                            query.getCount()));
        }
        merged.sort(hottest ? HOTTEST_FIRST : LATEST_FIRST);
        return merged.size() > query.getCount() ? merged.subList(0, query.getCount()) : merged;
    }

    /**
     * 随机取。先看每个栏目的内容编号从几号到几号，编号范围大的栏目被抽中的机会也大；
     * 每次挑一个栏目、在它的编号范围里随机挑一个数，取这个数后面最近的那一条。
     */
    private List<ContentRef> random(ContentQuery query) {
        List<IdRange> ranges = new ArrayList<>();
        long totalSpan = 0;
        for (Category category : query.getCategories()) {
            Long minId = queryMapper.findMinId(category.getTableName(), category.getId());
            Long maxId = queryMapper.findMaxId(category.getTableName(), category.getId());
            if (minId != null && maxId != null) {
                ranges.add(new IdRange(category.getTableName(), category.getId(), minId, maxId));
                totalSpan += maxId - minId + 1;
            }
        }
        Map<String, ContentRef> picked = new LinkedHashMap<>();
        if (ranges.isEmpty()) {
            return List.of();
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int attempts = query.getCount() * RANDOM_ATTEMPT_FACTOR;
        for (int i = 0; i < attempts && picked.size() < query.getCount(); i++) {
            IdRange range = pickRange(ranges, random.nextLong(totalSpan));
            long fromId = random.nextLong(range.minId(), range.maxId() + 1);
            Long excludeId = query.excludeIdIn(range.categoryId());
            ContentRef ref = queryMapper.findFirstFrom(range.table(), range.categoryId(), fromId, query,
                    excludeId);
            if (ref == null) {
                // 这个数后面没有符合条件的了，从这个栏目的头上找
                ref = queryMapper.findFirstFrom(range.table(), range.categoryId(), range.minId(), query,
                        excludeId);
            }
            if (ref != null) {
                picked.putIfAbsent(ref.getCategoryId() + ":" + ref.getContentId(), ref);
            }
        }
        return new ArrayList<>(picked.values());
    }

    /** position 是 0 到"全部栏目编号范围加起来"之间的一个数，落在哪个栏目的范围里就挑哪个栏目 */
    private IdRange pickRange(List<IdRange> ranges, long position) {
        long passed = 0;
        for (IdRange range : ranges) {
            passed += range.maxId() - range.minId() + 1;
            if (position < passed) {
                return range;
            }
        }
        return ranges.get(ranges.size() - 1);
    }

    /** 一个栏目的数据表里内容的编号范围 */
    private record IdRange(String table, int categoryId, long minId, long maxId) {
    }
}
