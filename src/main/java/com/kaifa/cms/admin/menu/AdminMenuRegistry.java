package com.kaifa.cms.admin.menu;

import java.util.List;

import org.springframework.stereotype.Component;

/**
 * 后台全部菜单的清单。以后新增功能菜单，只在这里加一行。
 * 分组的代号只是个名字；具体菜单的代号会存进角色的权限里，改了要同时改数据库里已有的权限。
 * "内容管理"这一组比较特别：左侧菜单里它下面列的不是"内容列表"这一项，而是当前站点的各个栏目，
 * 点栏目看这个栏目的内容；"内容列表"只在给角色勾权限时出现。
 */
@Component
public class AdminMenuRegistry {

    private final List<AdminMenu> groups = List.of(
            new AdminMenu("group-content", "内容管理", List.of(
                    new AdminMenu("content", "内容列表", "/admin/content"))),
            new AdminMenu("group-site", "核心", List.of(
                    new AdminMenu("category", "栏目管理", "/admin/category"),
                    new AdminMenu("template", "模板管理", "/admin/template"),
                    new AdminMenu("tag", "标签管理", "/admin/tag"),
                    new AdminMenu("link", "友情链接", "/admin/link"),
                    new AdminMenu("generate", "生成静态", "/admin/generate"),
                    new AdminMenu("file", "附件管理", "/admin/file"))),
            new AdminMenu("group-system", "系统管理", List.of(
                    new AdminMenu("site", "站点管理", "/admin/site"),
                    new AdminMenu("user", "用户管理", "/admin/user"),
                    new AdminMenu("role", "角色管理", "/admin/role"),
                    new AdminMenu("log", "操作日志", "/admin/log"))),
            new AdminMenu("group-stat", "统计", List.of(
                    new AdminMenu("stat", "概况", "/admin/stat"),
                    new AdminMenu("stat-source", "来源", "/admin/stat/source"),
                    new AdminMenu("stat-page", "受访页面", "/admin/stat/page"),
                    new AdminMenu("stat-region", "地区设备", "/admin/stat/region"),
                    new AdminMenu("stat-spider", "蜘蛛爬虫", "/admin/stat/spider"),
                    new AdminMenu("stat-log", "访问日志", "/admin/stat/log"))));

    public List<AdminMenu> getGroups() {
        return groups;
    }

    /** 按代号找具体菜单的名称，代号为空或者清单里没有返回 null */
    public String nameOf(String code) {
        for (AdminMenu group : groups) {
            for (AdminMenu menu : group.getChildren()) {
                if (menu.getCode().equals(code)) {
                    return menu.getName();
                }
            }
        }
        return null;
    }
}
