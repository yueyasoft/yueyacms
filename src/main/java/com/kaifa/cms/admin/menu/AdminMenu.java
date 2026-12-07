package com.kaifa.cms.admin.menu;

import java.util.List;

/**
 * 后台的一个菜单项。分组菜单带下级菜单，具体菜单没有下级。
 */
public class AdminMenu {

    /** 功能还没开发的菜单，统一进这个空白页地址 */
    private static final String BLANK_PAGE_PREFIX = "/admin/page/";

    private final String code;
    private final String name;
    private final String path;
    private final List<AdminMenu> children;

    /** 功能还没开发的具体菜单 */
    public AdminMenu(String code, String name) {
        this(code, name, BLANK_PAGE_PREFIX + code, List.of());
    }

    /** 功能已开发的具体菜单，path 是它的页面地址 */
    public AdminMenu(String code, String name, String path) {
        this(code, name, path, List.of());
    }

    /** 分组菜单 */
    public AdminMenu(String code, String name, List<AdminMenu> children) {
        this(code, name, null, children);
    }

    private AdminMenu(String code, String name, String path, List<AdminMenu> children) {
        this.code = code;
        this.name = name;
        this.path = path;
        this.children = List.copyOf(children);
    }

    /** 菜单代号，角色权限表里存的就是它 */
    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    /** 点击菜单后打开的地址，分组菜单没有地址 */
    public String getPath() {
        return path;
    }

    public List<AdminMenu> getChildren() {
        return children;
    }
}
