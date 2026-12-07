package com.kaifa.cms.system.user;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.system.role.RoleService;
import com.kaifa.cms.system.role.SysRole;

/**
 * 后台账号的业务规则：新增、修改、删除前的检查，以及修改密码。
 * 两条保护：
 * 1. 不能停用、删除自己，也不能改自己的角色，免得把自己关在门外；
 * 2. 只有超级管理员才能新增、修改、删除超级管理员账号。
 * 两条合起来，系统里永远至少留着一个能用的超级管理员。
 */
@Service
public class UserService {

    /** 登录账号：字母、数字、下划线，2 到 50 个字符 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{2,50}");
    private static final int NICKNAME_MAX_LENGTH = 50;
    private static final int PASSWORD_MIN_LENGTH = 6;
    /** 加密工具最多只认密码的前 72 个字节，再长就拒绝 */
    private static final int PASSWORD_MAX_BYTES = 72;
    private static final String USERNAME_USED_MESSAGE = "登录账号已被使用";
    private static final String MISSING_MESSAGE = "账号不存在，可能已被删除";
    private static final String SUPER_ONLY_MESSAGE = "只有超级管理员才能新增、修改、删除超级管理员账号";

    private final SysUserMapper userMapper;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserMapper userMapper, RoleService roleService, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
    }

    public List<SysUser> list() {
        return userMapper.findAll();
    }

    public SysUser find(long id) {
        return userMapper.findById(id);
    }

    /** 可以选的角色 */
    public List<SysRole> roles() {
        return roleService.list();
    }

    /**
     * 新增或修改账号，user 里没有编号就是新增。
     * password 是新密码：新增时必填；修改时留空表示不改密码。operatorId 是正在操作的人。
     */
    @Transactional
    public void save(SysUser user, String password, long operatorId) {
        Long id = user.getId();
        SysUser existing = null;
        if (id != null) {
            existing = userMapper.findById(id);
            if (existing == null) {
                throw new BusinessException(MISSING_MESSAGE);
            }
            // 登录账号建好以后不能改
            user.setUsername(existing.getUsername());
        }
        String nickname = TextInput.trimToNull(user.getNickname());
        user.setNickname(nickname);
        if (nickname == null || nickname.isEmpty()) {
            throw new BusinessException("请填写显示名称");
        }
        TextInput.checkLength("显示名称", nickname, NICKNAME_MAX_LENGTH);
        SysRole role = user.getRoleId() == null ? null : roleService.find(user.getRoleId());
        if (role == null) {
            throw new BusinessException("请选择角色");
        }
        boolean operatorIsSuper = isSuper(operatorId);
        if (!operatorIsSuper && (role.isAllModules() || (existing != null && isSuperRole(existing.getRoleId())))) {
            throw new BusinessException(SUPER_ONLY_MESSAGE);
        }
        boolean changePassword = password != null && !password.isEmpty();
        if (changePassword) {
            checkPassword(password);
        }
        if (existing == null) {
            insert(user, password, changePassword);
            return;
        }
        if (id == operatorId) {
            if (!user.isEnabled()) {
                throw new BusinessException("不能停用自己的账号");
            }
            if (!existing.getRoleId().equals(user.getRoleId())) {
                throw new BusinessException("不能修改自己的角色");
            }
        }
        if (userMapper.update(user) == 0) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (changePassword) {
            userMapper.updatePassword(id, passwordEncoder.encode(password));
        }
    }

    /** 删除账号。operatorId 是正在操作的人 */
    public void delete(long id, long operatorId) {
        if (id == operatorId) {
            throw new BusinessException("不能删除自己的账号");
        }
        SysUser existing = userMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (isSuperRole(existing.getRoleId()) && !isSuper(operatorId)) {
            throw new BusinessException(SUPER_ONLY_MESSAGE);
        }
        userMapper.delete(id);
    }

    /** 登录人修改自己的密码，要先核对原密码 */
    public void changeOwnPassword(long userId, String oldPassword, String newPassword, String confirmPassword) {
        SysUser user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new WrongPasswordException("原密码不正确");
        }
        checkPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("两次输入的新密码不一样");
        }
        if (newPassword.equals(oldPassword)) {
            throw new BusinessException("新密码不能和原密码一样");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(newPassword));
    }

    private void insert(SysUser user, String password, boolean hasPassword) {
        String username = user.getUsername() == null ? "" : user.getUsername().trim();
        user.setUsername(username);
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("登录账号只能用字母、数字和下划线，2 到 50 个字符");
        }
        if (!hasPassword) {
            throw new BusinessException("请填写密码");
        }
        if (userMapper.findByUsername(username) != null) {
            throw new BusinessException(USERNAME_USED_MESSAGE);
        }
        user.setPasswordHash(passwordEncoder.encode(password));
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(USERNAME_USED_MESSAGE);
        }
    }

    private void checkPassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN_LENGTH) {
            throw new BusinessException("密码至少 " + PASSWORD_MIN_LENGTH + " 位");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new BusinessException("密码太长了，最多 " + PASSWORD_MAX_BYTES + " 个字符（一个汉字算 3 个）");
        }
    }

    /** 这个账号是不是超级管理员 */
    private boolean isSuper(long userId) {
        SysUser user = userMapper.findById(userId);
        return user != null && isSuperRole(user.getRoleId());
    }

    private boolean isSuperRole(Integer roleId) {
        SysRole role = roleId == null ? null : roleService.find(roleId);
        return role != null && role.isAllModules();
    }
}
