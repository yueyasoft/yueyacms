package com.kaifa.cms.system.log;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.kaifa.cms.admin.auth.LoginUser;
import com.kaifa.cms.admin.menu.AdminMenuRegistry;
import com.kaifa.cms.common.PageResult;
import com.kaifa.cms.common.StringUtils;
import com.kaifa.cms.system.site.CurrentSite;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 操作日志：后台每做成一件事就记一笔（谁、什么时候、从哪个地址、做了什么），并提供分页查看。
 * 各个后台页面在操作成功后调用 record；操作失败的不记，只有登录失败例外。
 */
@Service
public class OperateLogService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OperateLogService.class);
    private static final int PAGE_SIZE = 20;
    private static final int USERNAME_MAX_LENGTH = 50;
    private static final int DETAIL_MAX_LENGTH = 1000;

    private final OperateLogMapper logMapper;
    private final CurrentSite currentSite;
    private final AdminMenuRegistry menuRegistry;

    public OperateLogService(OperateLogMapper logMapper, CurrentSite currentSite, AdminMenuRegistry menuRegistry) {
        this.logMapper = logMapper;
        this.currentSite = currentSite;
        this.menuRegistry = menuRegistry;
    }

    /**
     * 记一笔当前登录人的操作。moduleCode 是所属菜单的代号（不属于任何菜单传 null），
     * action 是做了什么，detail 是对象的名字等补充说明（没有传 null）。
     */
    public void record(String moduleCode, String action, String detail) {
        HttpServletRequest request = currentRequest();
        LoginUser loginUser = request == null ? null : (LoginUser) request.getAttribute(LoginUser.SESSION_KEY);
        Long userId = loginUser == null ? null : loginUser.getId();
        String username = loginUser == null ? null : loginUser.getUsername();
        save(userId, username, moduleCode, action, detail, request);
    }

    /** 记一笔登录：这时还没有"当前登录人"，所以由登录页面把账号传进来。登录失败时 userId 传 null */
    public void recordLogin(Long userId, String username, String action) {
        save(userId, username, null, action, null, currentRequest());
    }

    public PageResult<OperateLog> page(int siteId, int page) {
        long total = logMapper.countBySite(siteId);
        int validPage = PageResult.clampPage(page, PAGE_SIZE, total);
        List<OperateLog> items = logMapper.findPage(siteId, PageResult.offset(validPage, PAGE_SIZE), PAGE_SIZE);
        for (OperateLog item : items) {
            item.setModuleName(menuRegistry.nameOf(item.getModuleCode()));
        }
        return new PageResult<>(items, validPage, PAGE_SIZE, total);
    }

    /** 日志记不上不能连累正事：出错只在程序的运行记录里留一行，不往外抛 */
    private void save(Long userId, String username, String moduleCode, String action, String detail,
            HttpServletRequest request) {
        try {
            OperateLog log = new OperateLog();
            log.setSiteId(currentSite.getId());
            log.setUserId(userId);
            log.setUsername(cut(username, USERNAME_MAX_LENGTH));
            log.setModuleCode(moduleCode);
            log.setAction(action);
            log.setDetail(cut(detail, DETAIL_MAX_LENGTH));
            log.setIp(request == null ? null : request.getRemoteAddr());
            logMapper.insert(log);
        } catch (RuntimeException e) {
            LOGGER.warn("操作日志写入失败：{}", action, e);
        }
    }

    private HttpServletRequest currentRequest() {
        return StringUtils.currentRequest();
    }

    private String cut(String value, int maxLength) {
        return StringUtils.cut(value, maxLength);
    }
}
