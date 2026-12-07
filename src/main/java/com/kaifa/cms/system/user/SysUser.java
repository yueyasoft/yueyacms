package com.kaifa.cms.system.user;

import java.time.LocalDateTime;

import com.kaifa.cms.common.TimeText;

/**
 * 后台用户，对应数据表 sys_user。
 */
public class SysUser {

    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private Integer roleId;
    /** 角色的名称，只在列表里显示用，不存进用户表 */
    private String roleName;
    private boolean enabled;
    private LocalDateTime lastLoginAt;

    /** 最近登录时间的文字形式，从没登录过返回空字符串 */
    public String getLastLoginAtText() {
        return TimeText.format(lastLoginAt);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }
}
