package com.kaifa.cms.system.log;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.kaifa.cms.admin.auth.RequireMenu;
import com.kaifa.cms.system.site.CurrentSite;

/**
 * 后台操作日志页面：只能查看，不能修改和删除。
 */
@Controller
@RequestMapping("/admin/log")
@RequireMenu("log")
public class OperateLogController {

    private final OperateLogService logService;
    private final CurrentSite currentSite;

    public OperateLogController(OperateLogService logService, CurrentSite currentSite) {
        this.logService = logService;
        this.currentSite = currentSite;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", logService.page(currentSite.getId(), page));
        return "admin/log/list";
    }
}
