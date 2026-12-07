package com.kaifa.cms.system.role;

/**
 * 角色，对应数据表 sys_role。
 */
public class SysRole {

    private Integer id;
    private String name;
    private String description;
    /** 为 true 时拥有全部菜单，不用逐个勾选。只有程序自带的"超级管理员"是这样 */
    private boolean allModules;
    /** 为 true 时这个角色发布的内容要审核：点发布先变成待审核，改已经上线的内容也变回待审核。超级管理员不看这一项 */
    private boolean needReview;
    /** 有多少个账号在用这个角色，只在列表里显示用，不存进角色表 */
    private int userCount;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAllModules() {
        return allModules;
    }

    public void setAllModules(boolean allModules) {
        this.allModules = allModules;
    }

    public boolean isNeedReview() {
        return needReview;
    }

    public void setNeedReview(boolean needReview) {
        this.needReview = needReview;
    }

    public int getUserCount() {
        return userCount;
    }

    public void setUserCount(int userCount) {
        this.userCount = userCount;
    }
}
