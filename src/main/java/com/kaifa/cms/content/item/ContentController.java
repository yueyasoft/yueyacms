package com.kaifa.cms.content.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.tag.TagService;
import com.kaifa.cms.generate.ContentChange;
import com.kaifa.cms.generate.GenerateReport;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.role.RoleService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台内容列表页面：先选栏目，再看这个栏目的内容列表（可以搜索、筛选），新增、修改、发布、下线、置顶、删除，
 * 也可以勾选多条一起操作。每次改动以后，网站上受影响的静态页面马上重新生成。
 * 登录人所在的角色要审核时（见角色管理），"发布"是提交审核，内容先变成待审核；
 * 不用审核的人在列表里点"通过"让它上线，点"退回"让它变回草稿。
 * 删除是放进回收站（状态里选"在回收站"能看到），在那里恢复（直接上线）或者彻底删除。
 * 勾选的内容可以移动到同类型的别的栏目，移动后编号和网址都会变。
 * 网址里都带着栏目编号：/admin/content/栏目编号/...，因为内容编号只在本栏目内不重复。
 */
@Controller
@RequestMapping("/admin/content")
@RequireMenu(ContentController.MENU)
public class ContentController {

    /** 这个页面对应的菜单代号 */
    static final String MENU = "content";

    private static final String LIST_VIEW = "admin/content/list";
    private static final String FORM_VIEW = "admin/content/form";
    private static final String REDIRECT_HOME = "redirect:/admin/content";
    private static final String SINGLE_PAGE_MESSAGE = "单页栏目不发内容，这一页的东西请到「栏目管理」点它的「模板」来改";
    /** 表单里"发布"按钮提交的值 */
    private static final String ACTION_PUBLISH = "publish";
    private static final String REVIEWER_ONLY_MESSAGE = "你所在的角色发布的内容要审核，不能审核内容";
    private static final String IN_RECYCLE_BIN_MESSAGE = "这条内容在回收站里，要改请先恢复";
    /** 批量操作里"移动到"提交的值 */
    private static final String ACTION_MOVE = "move";

    private final ContentService contentService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final StaticGenerator generator;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;
    private final RoleService roleService;

    public ContentController(ContentService contentService, CategoryService categoryService, TagService tagService,
            StaticGenerator generator, CurrentSite currentSite, OperateLogService operateLog,
            RoleService roleService) {
        this.roleService = roleService;
        this.contentService = contentService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.generator = generator;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
    }

    /** 没指定栏目时，直接看排在最前面的那个能发内容的栏目；没有能发内容的栏目就显示提示 */
    @GetMapping
    public String home(Model model) {
        List<Category> categories = categoryService.list(currentSite.getId());
        for (Category category : categories) {
            if (!categoryService.isSinglePage(category)) {
                return redirectList(category.getId());
            }
        }
        model.addAttribute("categories", categories);
        return LIST_VIEW;
    }

    @GetMapping("/{categoryId}")
    public String list(@PathVariable int categoryId, ContentFilter filter,
            @RequestParam(defaultValue = "1") int page,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, Model model, RedirectAttributes redirect) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        model.addAttribute("categories", categoryService.list(currentSite.getId()));
        model.addAttribute("category", category);
        model.addAttribute("page", contentService.page(category, filter, page));
        model.addAttribute("filter", filter);
        model.addAttribute("marks", ContentMark.values());
        boolean review = needsReview(loginUser);
        model.addAttribute("needReview", review);
        model.addAttribute("batchActions", ContentBatchAction.available(review, filter.isRecycleBin()));
        model.addAttribute("moveTargets", filter.isRecycleBin() ? List.of() : moveTargets(category));
        return LIST_VIEW;
    }

    @GetMapping("/{categoryId}/new")
    public String newForm(@PathVariable int categoryId,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, Model model, RedirectAttributes redirect) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        Content content = new Content();
        List<CategoryField> fields = contentService.fields(category);
        model.addAttribute("needReview", needsReview(loginUser));
        return form(category, content, fields, contentService.fieldTexts(fields, content), "", model);
    }

    @GetMapping("/{categoryId}/{id}/edit")
    public String editForm(@PathVariable int categoryId, @PathVariable long id,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, Model model, RedirectAttributes redirect) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        Content content = contentService.findWithFields(category, id);
        if (content == null || content.isDeleted()) {
            redirect.addFlashAttribute("error", content == null ? "内容不存在，可能已被删除" : IN_RECYCLE_BIN_MESSAGE);
            return redirectList(categoryId);
        }
        List<CategoryField> fields = contentService.fields(category);
        model.addAttribute("needReview", needsReview(loginUser));
        return form(category, content, fields, contentService.fieldTexts(fields, content),
                tagService.tagText(category, id), model);
    }

    @PostMapping("/{categoryId}/save")
    public String save(@PathVariable int categoryId,
            @RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "") String title,
            @RequestParam(defaultValue = "") String cover,
            @RequestParam(defaultValue = "") String author,
            @RequestParam(defaultValue = "") String subtitle,
            @RequestParam(defaultValue = "") String keywords,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String source,
            @RequestParam(defaultValue = "") String sourceUrl,
            @RequestParam(defaultValue = "") String publishAt,
            @RequestParam(defaultValue = "false") boolean recommend,
            @RequestParam(defaultValue = "false") boolean headline,
            @RequestParam(defaultValue = "0") int sort,
            @RequestParam(defaultValue = "false") boolean top,
            @RequestParam(defaultValue = "") String tags,
            @RequestParam(defaultValue = "") String action,
            @RequestParam Map<String, String> parameters,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser,
            Model model, RedirectAttributes redirect) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        Content content = new Content();
        content.setId(id);
        content.setTitle(title);
        content.setCover(cover);
        content.setAuthor(author);
        content.setSubtitle(subtitle);
        content.setKeywords(keywords);
        content.setDescription(description);
        content.setSource(source);
        content.setSourceUrl(sourceUrl);
        content.setRecommend(recommend);
        content.setHeadline(headline);
        content.setSort(sort);
        content.setTop(top);
        content.setCreatedBy(loginUser.getId());
        Map<String, String> rawFields = ContentInput.rawFields(parameters);
        boolean publish = ACTION_PUBLISH.equals(action);
        boolean review = needsReview(loginUser);
        Content before = id == null ? null : contentService.find(category, id);
        boolean wasPublished = before != null && before.isPublished();
        if (before != null && before.isDeleted()) {
            redirect.addFlashAttribute("error", IN_RECYCLE_BIN_MESSAGE);
            return redirectList(categoryId);
        }
        ContentChange change = generator.watch(category);
        if (id != null) {
            generator.track(change, id);
        }
        try {
            content.setPublishAt(ContentInput.parseTime(publishAt));
            contentService.save(category, content, rawFields, tags, publish, review);
        } catch (BusinessException e) {
            // 新增到一半失败时编号可能已经填上，恢复成提交时的样子，表单才会仍然按"新增"显示
            content.setId(id);
            keepStatus(category, content);
            List<CategoryField> fields = contentService.fields(category);
            model.addAttribute("needReview", review);
            model.addAttribute("error", e.getMessage());
            return form(category, content, fields, contentService.fieldTextsFromRaw(fields, rawFields), tags, model);
        }
        operateLog.record(MENU, (id == null ? "新增内容" : "修改内容") + savedSuffix(publish, review, wasPublished),
                describe(category, content));
        redirect.addFlashAttribute("message", savedMessage(publish, review, wasPublished));
        generator.track(change, content.getId());
        regenerate(change, redirect);
        return redirectList(categoryId);
    }

    @PostMapping("/{categoryId}/{id}/publish")
    public String publish(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        boolean review = needsReview(loginUser);
        return listAction(categoryId, id, page, filter, redirect, review ? "提交审核" : "发布内容",
                review ? "已提交审核，审核通过后才上线" : "内容已发布",
                (category, contentId) -> contentService.publish(category, contentId, review));
    }

    @PostMapping("/{categoryId}/{id}/restore")
    public String restore(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        boolean review = needsReview(loginUser);
        return listAction(categoryId, id, page, filter, redirect, "从回收站恢复内容",
                review ? "已恢复，提交审核了，审核通过后上线" : "已恢复，内容已上线",
                (category, contentId) -> contentService.restore(category, contentId, review));
    }

    @PostMapping("/{categoryId}/{id}/purge")
    public String purge(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter, RedirectAttributes redirect) {
        return listAction(categoryId, id, page, filter, redirect, "彻底删除内容", "内容已彻底删除",
                contentService::purge);
    }

    @PostMapping("/{categoryId}/{id}/approve")
    public String approve(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        if (needsReview(loginUser)) {
            redirect.addFlashAttribute("error", REVIEWER_ONLY_MESSAGE);
            return backToList(categoryId, page, filter, redirect);
        }
        return listAction(categoryId, id, page, filter, redirect, "审核通过内容", "审核通过，内容已上线",
                contentService::approve);
    }

    @PostMapping("/{categoryId}/{id}/reject")
    public String reject(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        if (needsReview(loginUser)) {
            redirect.addFlashAttribute("error", REVIEWER_ONLY_MESSAGE);
            return backToList(categoryId, page, filter, redirect);
        }
        return listAction(categoryId, id, page, filter, redirect, "退回内容", "已退回，内容变回草稿",
                contentService::reject);
    }

    @PostMapping("/{categoryId}/{id}/offline")
    public String offline(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter, RedirectAttributes redirect) {
        return listAction(categoryId, id, page, filter, redirect, "下线内容", "内容已下线",
                contentService::offline);
    }

    @PostMapping("/{categoryId}/{id}/top")
    public String top(@PathVariable int categoryId, @PathVariable long id, @RequestParam boolean top,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter, RedirectAttributes redirect) {
        return listAction(categoryId, id, page, filter, redirect, top ? "置顶内容" : "取消置顶内容",
                top ? "内容已置顶" : "已取消置顶",
                (category, contentId) -> contentService.setMark(category, contentId, ContentMark.TOP, top));
    }

    /**
     * 对勾选的多条内容一起做一个操作。一条一条地做，某一条做不了（比如给草稿点下线）就跳过它接着做别的，
     * 最后告诉用户成了几条、几条没成。
     */
    @PostMapping("/{categoryId}/batch")
    public String batch(@PathVariable int categoryId, @RequestParam(required = false) List<Long> ids,
            @RequestParam(defaultValue = "") String action, @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) Integer moveTo,
            ContentFilter filter, @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser,
            RedirectAttributes redirect) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        if (ACTION_MOVE.equals(action)) {
            if (ids == null || ids.isEmpty()) {
                redirect.addFlashAttribute("error", "请先在列表左边勾选内容");
            } else {
                runMove(category, moveTo, ids, redirect);
            }
            return backToList(categoryId, page, filter, redirect);
        }
        boolean review = needsReview(loginUser);
        ContentBatchAction batchAction = ContentBatchAction.of(action);
        if (batchAction == null) {
            redirect.addFlashAttribute("error", "没有这个操作");
        } else if (review && batchAction.isReviewerOnly()) {
            redirect.addFlashAttribute("error", REVIEWER_ONLY_MESSAGE);
        } else if (ids == null || ids.isEmpty()) {
            redirect.addFlashAttribute("error", "请先在列表左边勾选内容");
        } else {
            runBatch(category, batchAction, review, ids, redirect);
        }
        return backToList(categoryId, page, filter, redirect);
    }

    private void runBatch(Category category, ContentBatchAction action, boolean review, List<Long> ids,
            RedirectAttributes redirect) {
        String label = action.labelFor(review);
        List<Long> done = new ArrayList<>();
        String firstFailure = null;
        ContentChange change = generator.watch(category);
        for (Long id : ids) {
            try {
                generator.track(change, id);
                action.apply(contentService, category, id, review);
                done.add(id);
            } catch (BusinessException e) {
                if (firstFailure == null) {
                    firstFailure = e.getMessage();
                }
            }
        }
        int failed = ids.size() - done.size();
        if (!done.isEmpty()) {
            operateLog.record(MENU, "批量" + label + "内容",
                    category.getName() + " " + done.size() + " 条（编号 " + joinIds(done) + "）");
            redirect.addFlashAttribute("message", label + "：成功 " + done.size() + " 条"
                    + (failed > 0 ? "，另有 " + failed + " 条没成功：" + firstFailure : ""));
            regenerate(change, redirect);
        } else {
            redirect.addFlashAttribute("error",
                    label + "：勾选的 " + failed + " 条都没成功：" + firstFailure);
        }
    }

    /**
     * 把勾选的内容移到目标栏目。一条一条地移，某一条移不了就跳过它接着移别的。
     * 移完原栏目这几条的页面删掉、两个栏目的列表页重新生成，新栏目里这几条的页面生成好
     */
    private void runMove(Category category, Integer moveTo, List<Long> ids, RedirectAttributes redirect) {
        Category target = moveTo == null ? null : categoryService.find(currentSite.getId(), moveTo);
        if (target == null || !moveTargets(category).stream().anyMatch(item -> item.getId().equals(target.getId()))) {
            redirect.addFlashAttribute("error", "请选一个同类型的其他栏目");
            return;
        }
        ContentChange from = generator.watch(category);
        ContentChange to = generator.watch(target);
        List<Long> done = new ArrayList<>();
        String firstFailure = null;
        for (Long id : ids) {
            try {
                generator.track(from, id);
                generator.track(to, contentService.move(category, id, target));
                done.add(id);
            } catch (BusinessException e) {
                if (firstFailure == null) {
                    firstFailure = e.getMessage();
                }
            }
        }
        int failed = ids.size() - done.size();
        if (done.isEmpty()) {
            redirect.addFlashAttribute("error", "移动：勾选的 " + failed + " 条都没成功：" + firstFailure);
            return;
        }
        operateLog.record(MENU, "移动内容", category.getName() + " → " + target.getName() + " " + done.size()
                + " 条（原编号 " + joinIds(done) + "）");
        redirect.addFlashAttribute("message", "已移到「" + target.getName() + "」：成功 " + done.size() + " 条"
                + (failed > 0 ? "，另有 " + failed + " 条没成功：" + firstFailure : "")
                + (category.getTableName().equals(target.getTableName())
                        ? "。大栏目和下级栏目之间移动，编号不变"
                        : "。移过去的内容编号和网址都变了，原来的页面已经删掉"));
        regenerate(from, redirect);
        regenerate(to, redirect);
    }

    /** 能移到哪些栏目：同一个站点里和它同类型的其他栏目 */
    private List<Category> moveTargets(Category category) {
        return categoryService.list(currentSite.getId()).stream()
                .filter(item -> !item.getId().equals(category.getId()))
                .filter(item -> item.getTypeCode() != null && item.getTypeCode().equals(category.getTypeCode()))
                .toList();
    }

    private String joinIds(List<Long> ids) {
        return String.join("、", ids.stream().map(String::valueOf).toList());
    }

    @PostMapping("/{categoryId}/{id}/delete")
    public String delete(@PathVariable int categoryId, @PathVariable long id,
            @RequestParam(defaultValue = "1") int page, ContentFilter filter, RedirectAttributes redirect) {
        return listAction(categoryId, id, page, filter, redirect, "删除内容（放进回收站）",
                "已放进回收站。在状态里选「在回收站」可以找回来", contentService::delete);
    }

    /** 列表上的一个操作：对某个栏目的某条内容做一件事 */
    private interface ContentAction {
        void run(Category category, long id);
    }

    /**
     * 列表上的各种操作：做完后回到原来那一页（搜索和筛选的条件也带回去），并显示成功或失败的提示。
     * logAction 是写进操作日志的操作名称。
     */
    private String listAction(int categoryId, long id, int page, ContentFilter filter, RedirectAttributes redirect,
            String logAction, String successMessage, ContentAction action) {
        Category category = findWritable(categoryId, redirect);
        if (category == null) {
            return categoryMissing(redirect);
        }
        // 先把内容取出来，删除以后就取不到标题了
        Content content = contentService.find(category, id);
        if (content == null) {
            redirect.addFlashAttribute("error", "内容不存在，可能已被删除");
            return backToList(categoryId, page, filter, redirect);
        }
        try {
            ContentChange change = generator.watch(category);
            generator.track(change, id);
            action.run(category, id);
            operateLog.record(MENU, logAction, describe(category, content));
            redirect.addFlashAttribute("message", successMessage);
            regenerate(change, redirect);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return backToList(categoryId, page, filter, redirect);
    }

    /** 内容改完以后把网站上受影响的页面重新生成。有页面没生成出来时，在成功的提示下面再给一条提示 */
    private void regenerate(ContentChange change, RedirectAttributes redirect) {
        GenerateReport report = generator.contentChanged(change);
        if (report.hasErrors()) {
            redirect.addFlashAttribute("error", "内容本身已经保存好了，但是" + report.errorSummary());
        }
    }

    /** 回到列表原来的那一页，搜索和筛选的条件也带回去 */
    private String backToList(int categoryId, int page, ContentFilter filter, RedirectAttributes redirect) {
        redirect.addAttribute("page", page);
        filter.addTo(redirect);
        return redirectList(categoryId);
    }

    /** 登录人所在的角色发布的内容要不要审核 */
    private boolean needsReview(LoginUser loginUser) {
        return roleService.needsReview(loginUser.getRoleId());
    }

    /** 保存以后写进操作日志的那半句。wasPublished 是保存以前是不是已经上线 */
    private String savedSuffix(boolean publish, boolean review, boolean wasPublished) {
        if (review && wasPublished) {
            return "（改了已上线的内容，撤下重新审核）";
        }
        if (!publish) {
            return "";
        }
        return review ? "并提交审核" : "并发布";
    }

    /** 保存成功以后的提示。wasPublished 是保存以前是不是已经上线 */
    private String savedMessage(boolean publish, boolean review, boolean wasPublished) {
        if (review && wasPublished) {
            return "内容已保存。改了已经上线的内容要重新审核，审核通过以前网站上先撤下了";
        }
        if (!publish) {
            return "内容已保存";
        }
        return review ? "已提交审核，审核通过后才上线" : "内容已发布";
    }

    /** 写进操作日志的内容说明：栏目名称《标题》（编号） */
    private String describe(Category category, Content content) {
        return category.getName() + "《" + content.getTitle() + "》（编号 " + content.getId() + "）";
    }

    /** 保存出错重新显示表单时，把内容现在的状态带上，页面按它决定显示哪些按钮 */
    private void keepStatus(Category category, Content content) {
        if (content.getId() == null) {
            return;
        }
        Content saved = contentService.find(category, content.getId());
        if (saved != null) {
            content.setStatus(saved.getStatus());
        }
    }

    /**
     * 当前站点里这个栏目，单页栏目给不了：单页栏目不发内容。
     * 栏目不存在、是单页栏目都返回 null；单页栏目会先放一条提示。
     */
    private Category findWritable(int categoryId, RedirectAttributes redirect) {
        Category category = categoryService.find(currentSite.getId(), categoryId);
        if (category != null && categoryService.isSinglePage(category)) {
            redirect.addFlashAttribute("error", SINGLE_PAGE_MESSAGE);
            return null;
        }
        return category;
    }

    private String categoryMissing(RedirectAttributes redirect) {
        // 单页栏目的时候上面已经给过提示了，别盖掉
        if (redirect.getFlashAttributes().get("error") == null) {
            redirect.addFlashAttribute("error", "栏目不存在，可能已被删除");
        }
        return backToContent();
    }

    /**
     * 回到内容列表：直接给出能发内容的第一个栏目的地址，不经过 /admin/content 再跳一次，
     * 免得连着跳两次把上面的提示弄丢。一个能发内容的栏目都没有就回 /admin/content 显示提示页。
     */
    private String backToContent() {
        for (Category category : categoryService.list(currentSite.getId())) {
            if (!categoryService.isSinglePage(category)) {
                return redirectList(category.getId());
            }
        }
        return REDIRECT_HOME;
    }

    private String redirectList(int categoryId) {
        return "redirect:/admin/content/" + categoryId;
    }

    /** 显示表单。fields 是这个栏目的字段，fieldTexts 是要填进各字段输入框的文字，tagText 是要填进标签输入框的文字 */
    private String form(Category category, Content content, List<CategoryField> fields,
            Map<String, String> fieldTexts, String tagText, Model model) {
        model.addAttribute("category", category);
        model.addAttribute("content", content);
        model.addAttribute("fields", fields);
        model.addAttribute("fieldTexts", fieldTexts);
        model.addAttribute("tagText", tagText);
        return FORM_VIEW;
    }
}
