package com.kaifa.cms.admin.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.kaifa.cms.system.user.SysUser;
import com.kaifa.cms.system.user.SysUserMapper;

/**
 * 核对账号密码。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    /** 账号不存在时也拿它比对一次，让两种失败耗时接近，别人无法靠快慢猜出账号是否存在 */
    private final String placeholderHash;

    public AuthService(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.placeholderHash = passwordEncoder.encode("placeholder");
    }

    /**
     * 账号密码正确且账号启用时返回登录人信息，否则返回 null。
     */
    public LoginUser login(String username, String password) {
        SysUser user = userMapper.findByUsername(username);
        if (user == null) {
            passwordEncoder.matches(password, placeholderHash);
            return null;
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash()) || !user.isEnabled()) {
            return null;
        }
        userMapper.updateLastLoginTime(user.getId());
        return toLoginUser(user);
    }

    /**
     * 每次访问后台时重新读一遍登录人：账号被删除或停用了返回 null（要求重新登录），
     * 否则返回最新的显示名称和角色，这样改角色、停用账号马上生效，不用等对方重新登录。
     */
    public LoginUser refresh(LoginUser loginUser) {
        SysUser user = userMapper.findById(loginUser.getId());
        if (user == null || !user.isEnabled()) {
            return null;
        }
        return toLoginUser(user);
    }

    private LoginUser toLoginUser(SysUser user) {
        return new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRoleId());
    }
}
