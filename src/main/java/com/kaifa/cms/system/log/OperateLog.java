package com.kaifa.cms.system.log;

import java.time.LocalDateTime;

import com.kaifa.cms.common.TimeText;

/**
 * 一条操作日志，对应数据表 log_operate。
 */
public class OperateLog {

    private Long id;
    private Integer siteId;
    private Long userId;
    private String username;
    /** 操作属于哪个菜单；登录、退出、修改密码不属于任何菜单，为空 */
    private String moduleCode;
    /** 菜单的名称，只在列表里显示用，不存进日志表 */
    private String moduleName;
    private String action;
    private String detail;
    private String ip;
    private LocalDateTime createdAt;

    /** 操作时间的文字形式 */
    public String getCreatedAtText() {
        return TimeText.format(createdAt);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getSiteId() {
        return siteId;
    }

    public void setSiteId(Integer siteId) {
        this.siteId = siteId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getModuleCode() {
        return moduleCode;
    }

    public void setModuleCode(String moduleCode) {
        this.moduleCode = moduleCode;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
