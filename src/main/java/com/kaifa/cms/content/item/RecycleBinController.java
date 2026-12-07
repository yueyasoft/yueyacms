package com.kaifa.cms.content.item;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.generate.ContentChange;
import com.kaifa.cms.generate.GenerateReport;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.log.OperateLogService;
import com.kaifa.cms.system.role.RoleService;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台「回收站」：当前站点所有栏目回收站里的内容放在一页看，每条写着是哪个栏目的，
 * 可以一条一条或者勾选多条恢复（直接上线，要审核的人恢复成待审核）、彻底删除。
 * 每个栏目自己的内容列表里，状态选"在回收站"也能看到同样的内容。
 * 一条内容用"栏目编号-内容编号"指明，因为内容编号只在本栏目内不重复。
 */
@Controller
@RequestMapping("/admin/content/recycle")
@RequireMenu(ContentController.MENU)
public class RecycleBinController {

    private static final String VIEW = "admin/content/recycle";
    private static final String REDIRECT = "redirect:/admin/content/recycle";
    private static final int PAGE_SIZE = 20;
    private static final String RESTORE = "restore";
    private static final String PURGE = "purge";

    private final ContentService contentService;
    private final CategoryService categoryService;
    private final StaticGenerator generator;
    private final CurrentSite currentSite;
    private final OperateLogService operateLog;
    private final RoleService roleService;

    public RecycleBinController(ContentService contentService, CategoryService categoryService,
            StaticGenerator generator, CurrentSite currentSite, OperateLogService operateLog,
            RoleService roleService) {
        this.contentService = contentService;
        this.categoryService = categoryService;
        this.generator = generator;
        this.currentSite = currentSite;
        this.operateLog = operateLog;
        this.roleService = roleService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        List<Content> all = new ArrayList<>();
        for (Category category : writableCategories()) {
            all.addAll(contentService.deletedOf(category));
        }
        all.sort(Comparator.comparing(Content::getUpdatedAt, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())));
        int validPage = PageResult.clampPage(page, PAGE_SIZE, all.size());
        int from = Math.min(PageResult.offset(validPage, PAGE_SIZE), all.size());
        int to = Math.min(from + PAGE_SIZE, all.size());
        model.addAttribute("page", new PageResult<>(List.copyOf(all.subList(from, to)), validPage, PAGE_SIZE, all.size()));
        model.addAttribute("recycleBin", true);
        return VIEW;
    }

    /** 恢复或者彻底删除一条或者勾选的多条。ids 每一项是"栏目编号-内容编号"；一条做不了就跳过它接着做别的 */
    @PostMapping
    public String apply(@RequestParam(required = false) List<String> ids, @RequestParam(defaultValue = "") String action,
            @RequestParam(defaultValue = "1") int page,
            @RequestAttribute(LoginUser.SESSION_KEY) LoginUser loginUser, RedirectAttributes redirect) {
        redirect.addAttribute("page", page);
        boolean restore = RESTORE.equals(action);
        if (!restore && !PURGE.equals(action)) {
            redirect.addFlashAttribute("error", "没有这个操作");
            return REDIRECT;
        }
        if (ids == null || ids.isEmpty()) {
            redirect.addFlashAttribute("error", "请先在列表左边勾选内容");
            return REDIRECT;
        }
        boolean review = roleService.needsReview(loginUser.getRoleId());
        String label = restore ? "恢复" : "彻底删除";
        List<String> done = new ArrayList<>();
        String firstFailure = null;
        List<ContentChange> changes = new ArrayList<>();
        for (String key : ids) {
            try {
                Target target = target(key);
                if (restore) {
                    contentService.restore(target.category(), target.id(), review);
                    ContentChange change = generator.watch(target.category());
                    generator.track(change, target.id());
                    changes.add(change);
                } else {
                    contentService.purge(target.category(), target.id());
                }
                done.add(target.category().getName() + " " + target.id());
            } catch (BusinessException e) {
                if (firstFailure == null) {
                    firstFailure = e.getMessage();
                }
            }
        }
        int failed = ids.size() - done.size();
        if (done.isEmpty()) {
            redirect.addFlashAttribute("error", label + "：勾选的 " + failed + " 条都没成功：" + firstFailure);
            return REDIRECT;
        }
        operateLog.record(ContentController.MENU, "回收站" + label + "内容",
                done.size() + " 条（" + String.join("、", done) + "）");
        String after = restore ? (review ? "，已提交审核，审核通过后上线" : "，已经上线") : "";
        redirect.addFlashAttribute("message", label + "：成功 " + done.size() + " 条" + after
                + (failed > 0 ? "。另有 " + failed + " 条没成功：" + firstFailure : ""));
        for (ContentChange change : changes) {
            GenerateReport report = generator.contentChanged(change);
            if (report.hasErrors()) {
                redirect.addFlashAttribute("error", "内容已经恢复了，但是" + report.errorSummary());
            }
        }
        return REDIRECT;
    }

    /** 一条内容：哪个栏目、第几号 */
    private record Target(Category category, long id) {
    }

    /** 把"栏目编号-内容编号"认出来；栏目不是当前站点的、是单页栏目、写法不对都算没有这条内容 */
    private Target target(String key) {
        String[] parts = key == null ? new String[0] : key.split("-");
        try {
            if (parts.length == 2) {
                Category category = categoryService.find(currentSite.getId(), Integer.parseInt(parts[0]));
                if (category != null && !categoryService.isSinglePage(category)) {
                    return new Target(category, Long.parseLong(parts[1]));
                }
            }
        } catch (NumberFormatException e) {
            // 写法不对，当作没有这条内容
        }
        throw new BusinessException("内容不存在，可能已被删除");
    }

    /** 能发内容的栏目（单页栏目没有内容，也就没有回收站） */
    private List<Category> writableCategories() {
        return categoryService.list(currentSite.getId()).stream()
                .filter(category -> !categoryService.isSinglePage(category))
                .toList();
    }
}
