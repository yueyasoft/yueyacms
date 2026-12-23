package com.kaifa.cms.front;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.SpecialFolder;
import com.kaifa.cms.content.query.ContentOrder;
import com.kaifa.cms.content.query.ContentQuery;
import com.kaifa.cms.content.query.ContentQueryService;
import com.kaifa.cms.content.query.QueryCache;
import com.kaifa.cms.content.tag.Tag;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.system.site.Site;

import freemarker.core.Environment;
import freemarker.template.TemplateBooleanModel;
import freemarker.template.TemplateDirectiveBody;
import freemarker.template.TemplateDirectiveModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;
import freemarker.template.TemplateModelException;
import freemarker.template.TemplateNumberModel;
import freemarker.template.TemplateScalarModel;
import freemarker.template.utility.DeepUnwrap;

/**
 * 前台模板里的"调用内容"标签 contentList：在任何前台模板里取一批已发布的内容来显示。
 * <pre>
 * &lt;@contentList category="xinwen,chanpin" order="hot" count=10 ; items&gt;
 *     &lt;#list items as item&gt;...&lt;/#list&gt;
 * &lt;/@contentList&gt;
 * </pre>
 * 可以写的条件（都可以不写）：
 * category 从哪些栏目里取：current 当前栏目，all 全部栏目，others 除当前栏目以外的，
 * source 当前专题栏目设的调用栏目（只能用在专题栏目的页面上），或者写栏目英文代号（多个用逗号隔开）。
 * 写的英文代号站点里没有就报错。
 * 指到大栏目时（current 在大栏目的页面上、或者写大栏目的英文代号），连它的下级栏目一起取，和大栏目的栏目页一样；
 * 不写时：在栏目页、内容页上是当前栏目，在首页、标签页上是全部栏目；
 * order 排法：latest 最新（默认），hot 浏览量最多，random 随机；
 * count 取多少条，默认 10，最多 100；
 * sameTags=true 只要和当前这条内容有相同标签的（只能用在内容页上）；
 * sameKeywords=true 只要标签或关键词里有当前这条内容的关键词的（只能用在内容页上，专题页就靠它聚内容）：
 * 当前内容的关键词按逗号拆成一个一个的词，别的内容打的标签、或者关键词拆开后的某个词和其中一个完全相同就算；
 * 不能和 sameTags、tag 一起写；
 * tag 只要打了这个标签的，写标签名称，多个用逗号隔开，写的标签站点里没有就报错；
 * coverOnly=true 只要有缩略图的；recommend=true 只要推荐的；headline=true 只要头条的；top=true 只要置顶的；
 * excludeCurrent=false 不排除当前这条内容（默认排除，只在内容页上有意义）。
 * 取到的每一条有标题、副标题、描述、缩略图、作者、发布时间、浏览量、所属栏目，
 * 还有它所在栏目自己的全部字段，用 item.fields.字段代号 取（例如软件的 item.fields.android_url、产品的 item.fields.price）；
 * 一次从几个栏目里取时，每条带的是它自己那个栏目的字段。
 * 整批生成时页面里带着 QueryCache，条件一样的调用共用一次的结果（sameTags、sameKeywords 每页不一样，不共用）。
 */
@Component
public class ContentListDirective implements TemplateDirectiveModel {

    /** 这个标签在模板里的名字 */
    public static final String NAME = "contentList";

    private static final String CURRENT = "current";
    private static final String ALL = "all";
    private static final String OTHERS = "others";
    private static final String SOURCE = "source";
    private static final int DEFAULT_COUNT = 10;
    private static final int MAX_COUNT = 100;
    private static final Set<String> PARAMETERS = Set.of("category", "order", "count", "sameTags", "sameKeywords", "tag",
            "coverOnly", "recommend", "headline", "top", "excludeCurrent");

    private final ContentQueryService queryService;
    private final TagService tagService;

    public ContentListDirective(ContentQueryService queryService, TagService tagService) {
        this.queryService = queryService;
        this.tagService = tagService;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
            throws TemplateException, IOException {
        for (Object name : params.keySet()) {
            if (!PARAMETERS.contains(name)) {
                throw new TemplateModelException(NAME + " 不认识条件 " + name + "，能写的条件有：" + PARAMETERS);
            }
        }
        if (loopVars.length != 1 || body == null) {
            throw new TemplateModelException(NAME + " 的写法是 <@" + NAME + " 条件 ; items>...</@" + NAME
                    + ">，分号后面要写一个名字用来接取到的内容");
        }
        Site site = (Site) pageVariable(env, "site");
        Category currentCategory = (Category) pageVariable(env, "category");
        Content currentContent = (Content) pageVariable(env, "content");
        @SuppressWarnings("unchecked")
        List<Category> allCategories = (List<Category>) pageVariable(env, "categories");
        if (site == null || allCategories == null) {
            throw new TemplateModelException(NAME + " 只能用在前台页面的模板里");
        }

        ContentQuery query = new ContentQuery();
        query.setCategories(categories(text(params, "category"), currentCategory, allCategories));
        query.setOrder(order(text(params, "order")));
        query.setCount(count(params));
        query.setCoverOnly(flag(params, "coverOnly", false));
        query.setRecommendOnly(flag(params, "recommend", false));
        query.setHeadlineOnly(flag(params, "headline", false));
        query.setTopOnly(flag(params, "top", false));
        query.setTagIds(tagIds(params, site, currentCategory, currentContent));
        if (flag(params, "sameKeywords", false)) {
            if (query.getTagIds() != null) {
                throw new TemplateModelException(NAME + " 的 sameKeywords 不能和 sameTags、tag 一起写");
            }
            if (currentContent == null) {
                throw new TemplateModelException(NAME + " 的 sameKeywords 只能用在内容页上");
            }
            List<String> words = SpecialFolder.words(currentContent.getKeywords());
            List<Long> wordTagIds = new ArrayList<>();
            for (String word : words) {
                Tag tag = tagService.findByName(site.getId(), word);
                if (tag != null) {
                    wordTagIds.add(tag.getId());
                }
            }
            query.setWords(words);
            query.setWordTagIds(wordTagIds);
        }
        if (currentContent != null && currentCategory != null && flag(params, "excludeCurrent", true)) {
            query.exclude(currentCategory.getId(), currentContent.getId());
        }
        // sameTags、sameKeywords 的结果跟着当前这条内容变，每页都不一样，不共用
        boolean perPage = flag(params, "sameTags", false) || query.getWords() != null;
        QueryCache cache = perPage ? null : (QueryCache) pageVariable(env, QueryCache.MODEL_KEY);
        List<Content> contents = query.getCategories().isEmpty() ? List.of() : queryService.list(query, cache);
        loopVars[0] = env.getObjectWrapper().wrap(contents);
        body.render(env.getOut());
    }

    /** 从哪些栏目里取。all 是站点的全部栏目 */
    private List<Category> categories(String text, Category current, List<Category> all)
            throws TemplateModelException {
        String choice = text == null ? (current == null ? ALL : CURRENT) : text.trim();
        if (ALL.equals(choice)) {
            return all;
        }
        if (SOURCE.equals(choice)) {
            if (current == null || current.getSourceCategoryId() == 0) {
                throw new TemplateModelException(NAME + " 的 category=\"" + SOURCE
                        + "\" 只能用在专题栏目的页面上，这个页面的栏目没有设调用栏目");
            }
            List<Integer> sourceIds = withChildren(all, current.getSourceCategoryId());
            return all.stream().filter(item -> sourceIds.contains(item.getId())).toList();
        }
        if (CURRENT.equals(choice) || OTHERS.equals(choice)) {
            if (current == null) {
                throw new TemplateModelException(NAME + " 的 category=\"" + choice
                        + "\" 只能用在栏目页和内容页上，这个页面没有当前栏目");
            }
            boolean wantCurrent = CURRENT.equals(choice);
            List<Integer> currentIds = withChildren(all, current.getId());
            return all.stream().filter(item -> currentIds.contains(item.getId()) == wantCurrent).toList();
        }
        List<String> codes = Arrays.stream(choice.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        List<Integer> chosenIds = new ArrayList<>();
        for (String code : codes) {
            Category chosen = all.stream().filter(item -> item.getCode().equals(code)).findFirst().orElse(null);
            if (chosen == null) {
                throw new TemplateModelException(NAME + " 的 category 里写的 " + code + " 不是这个站点的栏目英文代号");
            }
            chosenIds.addAll(withChildren(all, chosen.getId()));
        }
        return all.stream().filter(item -> chosenIds.contains(item.getId())).toList();
    }

    /** 这个栏目和它的下级栏目的编号（下级栏目没有下级，就是它自己） */
    private List<Integer> withChildren(List<Category> all, Integer id) {
        List<Integer> ids = new ArrayList<>();
        ids.add(id);
        all.stream().filter(item -> item.getParentId() == id).forEach(item -> ids.add(item.getId()));
        return ids;
    }

    private ContentOrder order(String text) throws TemplateModelException {
        if (text == null) {
            return ContentOrder.LATEST;
        }
        ContentOrder order = ContentOrder.ofCode(text.trim());
        if (order == null) {
            throw new TemplateModelException(NAME + " 的 order 只能写 latest（最新）、hot（浏览量最多）、random（随机）");
        }
        return order;
    }

    @SuppressWarnings("rawtypes")
    private int count(Map params) throws TemplateModelException {
        Object value = params.get("count");
        if (value == null) {
            return DEFAULT_COUNT;
        }
        if (!(value instanceof TemplateNumberModel number)) {
            throw new TemplateModelException(NAME + " 的 count 要写数字，例如 count=10");
        }
        int count = number.getAsNumber().intValue();
        if (count < 1 || count > MAX_COUNT) {
            throw new TemplateModelException(NAME + " 的 count 要在 1 到 " + MAX_COUNT + " 之间");
        }
        return count;
    }

    /** 按标签找时要找的标签编号；没写 sameTags 和 tag 返回 null，表示不按标签找 */
    @SuppressWarnings("rawtypes")
    private List<Long> tagIds(Map params, Site site, Category currentCategory, Content currentContent)
            throws TemplateModelException {
        boolean sameTags = flag(params, "sameTags", false);
        String tagText = text(params, "tag");
        if (!sameTags && tagText == null) {
            return null;
        }
        List<Long> tagIds = new ArrayList<>();
        if (sameTags) {
            if (currentContent == null || currentCategory == null) {
                throw new TemplateModelException(NAME + " 的 sameTags 只能用在内容页上");
            }
            tagService.tagsOf(currentCategory, currentContent.getId()).forEach(tag -> tagIds.add(tag.getId()));
        }
        if (tagText != null) {
            for (String name : tagText.split("[,，]")) {
                if (name.isBlank()) {
                    continue;
                }
                Tag tag = tagService.findByName(site.getId(), name.trim());
                if (tag == null) {
                    throw new TemplateModelException(NAME + " 的 tag 里写的 " + name.trim() + " 不是这个站点的标签");
                }
                tagIds.add(tag.getId());
            }
        }
        return tagIds;
    }

    @SuppressWarnings("rawtypes")
    private String text(Map params, String name) throws TemplateModelException {
        Object value = params.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof TemplateScalarModel scalar)) {
            throw new TemplateModelException(NAME + " 的 " + name + " 要写成带引号的文字，例如 " + name + "=\"...\"");
        }
        return scalar.getAsString();
    }

    @SuppressWarnings("rawtypes")
    private boolean flag(Map params, String name, boolean defaultValue) throws TemplateModelException {
        Object value = params.get(name);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof TemplateBooleanModel flag)) {
            throw new TemplateModelException(NAME + " 的 " + name + " 要写 true 或 false，不带引号");
        }
        return flag.getAsBoolean();
    }

    /** 取页面里的一样东西（站点、当前栏目、当前内容……），页面里没有返回 null */
    private Object pageVariable(Environment env, String name) throws TemplateModelException {
        TemplateModel model = env.getDataModel().get(name);
        return model == null ? null : DeepUnwrap.unwrap(model);
    }
}
