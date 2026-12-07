package com.kaifa.cms.system.role;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaifa.cms.admin.menu.AdminMenu;
import com.kaifa.cms.admin.menu.AdminMenuRegistry;
import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;

/**
 * 角色的业务规则：保存前检查、删除前检查。
 * 程序自带的"超级管理员"角色拥有全部菜单，不允许修改和删除。
 */
@Service
public class RoleService {

    private static final int NAME_MAX_LENGTH = 50;
    private static final int DESCRIPTION_MAX_LENGTH = 200;
    private static final String NAME_USED_MESSAGE = "角色名称已被使用";
    private static final String MISSING_MESSAGE = "角色不存在，可能已被删除";
    private static final String BUILT_IN_MESSAGE = "超级管理员角色固定拥有全部菜单，不能修改和删除";

    private final SysRoleMapper roleMapper;
    private final AdminMenuRegistry menuRegistry;

    public RoleService(SysRoleMapper roleMapper, AdminMenuRegistry menuRegistry) {
        this.roleMapper = roleMapper;
        this.menuRegistry = menuRegistry;
    }

    public List<SysRole> list() {
        return roleMapper.findAll();
    }

    public SysRole find(int id) {
        return roleMapper.findById(id);
    }

    /** 这个角色发布的内容要不要审核。超级管理员固定不用；角色不存在时按要审核算，宁严勿松 */
    public boolean needsReview(int roleId) {
        SysRole role = roleMapper.findById(roleId);
        return role == null || !role.isAllModules() && role.isNeedReview();
    }

    /** 角色勾选了哪些菜单 */
    public List<String> moduleCodes(int roleId) {
        return roleMapper.findModuleCodes(roleId);
    }

    /** 全部菜单分组，给角色表单列出可勾选的菜单 */
    public List<AdminMenu> menuGroups() {
        return menuRegistry.getGroups();
    }

    /** 把菜单代号换成菜单名称，用顿号连起来；一个都没有返回"无" */
    public String menuNames(List<String> moduleCodes) {
        List<String> names = moduleCodes.stream().distinct().map(menuRegistry::nameOf).toList();
        return names.isEmpty() ? "无" : String.join("、", names);
    }

    /** 新增或修改角色，role 里没有编号就是新增。moduleCodes 是勾选的菜单代号 */
    @Transactional
    public void save(SysRole role, List<String> moduleCodes) {
        String name = TextInput.trimToNull(role.getName());
        String description = TextInput.trimToNull(role.getDescription());
        role.setName(name);
        role.setDescription(description);
        if (name == null || name.isEmpty()) {
            throw new BusinessException("请填写角色名称");
        }
        TextInput.checkLength("角色名称", name, NAME_MAX_LENGTH);
        TextInput.checkLength("角色说明", description, DESCRIPTION_MAX_LENGTH);
        Set<String> codes = validCodes(moduleCodes);
        Integer id = role.getId();
        if (id != null) {
            requireEditable(id);
        }
        if (roleMapper.countByName(name, id == null ? 0 : id) > 0) {
            throw new BusinessException(NAME_USED_MESSAGE);
        }
        try {
            if (id == null) {
                roleMapper.insert(role);
            } else if (roleMapper.update(role) == 0) {
                throw new BusinessException(MISSING_MESSAGE);
            }
        } catch (DuplicateKeyException e) {
            throw new BusinessException(NAME_USED_MESSAGE);
        }
        roleMapper.deleteModules(role.getId());
        for (String code : codes) {
            roleMapper.insertModule(role.getId(), code);
        }
    }

    /** 删除角色。还有账号在用时不允许删除 */
    @Transactional
    public void delete(int id) {
        requireEditable(id);
        if (roleMapper.countUsers(id) > 0) {
            throw new BusinessException("还有账号在用这个角色，请先把这些账号改成别的角色");
        }
        if (roleMapper.delete(id) == 0) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        roleMapper.deleteModules(id);
    }

    private void requireEditable(int id) {
        SysRole existing = roleMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (existing.isAllModules()) {
            throw new BusinessException(BUILT_IN_MESSAGE);
        }
    }

    /** 去掉重复的；出现了菜单清单里没有的代号就拒绝 */
    private Set<String> validCodes(List<String> moduleCodes) {
        Set<String> known = new LinkedHashSet<>();
        for (AdminMenu group : menuRegistry.getGroups()) {
            for (AdminMenu menu : group.getChildren()) {
                known.add(menu.getCode());
            }
        }
        Set<String> codes = new LinkedHashSet<>(moduleCodes);
        if (!known.containsAll(codes)) {
            throw new BusinessException("勾选的菜单不存在，请刷新页面后重试");
        }
        return codes;
    }
}
