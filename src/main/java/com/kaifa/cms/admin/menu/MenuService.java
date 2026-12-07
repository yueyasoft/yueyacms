package com.kaifa.cms.admin.menu;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.kaifa.cms.system.role.SysRole;
import com.kaifa.cms.system.role.SysRoleMapper;

/**
 * 按角色算出能看到哪些菜单。
 */
@Service
public class MenuService {

    private final AdminMenuRegistry registry;
    private final SysRoleMapper roleMapper;

    public MenuService(AdminMenuRegistry registry, SysRoleMapper roleMapper) {
        this.registry = registry;
        this.roleMapper = roleMapper;
    }

    /**
     * 返回某个角色能看到的菜单分组，一个可用菜单都没有的分组不返回。
     */
    public List<AdminMenu> visibleMenus(int roleId) {
        SysRole role = roleMapper.findById(roleId);
        if (role == null) {
            return List.of();
        }
        if (role.isAllModules()) {
            return registry.getGroups();
        }
        Set<String> allowed = new HashSet<>(roleMapper.findModuleCodes(roleId));
        List<AdminMenu> result = new ArrayList<>();
        for (AdminMenu group : registry.getGroups()) {
            List<AdminMenu> children = group.getChildren().stream()
                    .filter(menu -> allowed.contains(menu.getCode()))
                    .toList();
            if (!children.isEmpty()) {
                result.add(new AdminMenu(group.getCode(), group.getName(), children));
            }
        }
        return result;
    }

    /**
     * 在能看到的菜单里按代号找具体菜单，找不到（没有权限或代号不存在）返回 null。
     */
    public AdminMenu findVisibleMenu(List<AdminMenu> visibleMenus, String code) {
        for (AdminMenu group : visibleMenus) {
            for (AdminMenu menu : group.getChildren()) {
                if (menu.getCode().equals(code)) {
                    return menu;
                }
            }
        }
        return null;
    }
}
