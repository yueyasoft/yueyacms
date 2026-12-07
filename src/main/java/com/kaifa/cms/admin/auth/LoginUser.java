package com.kaifa.cms.admin.auth;

import java.io.Serializable;

/**
 * 当前登录人的信息，登录成功后存在会话里。不含密码。
 */
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 存进会话时用的名字 */
    public static final String SESSION_KEY = "loginUser";

    private final long id;
    private final String username;
    private final String nickname;
    private final int roleId;

    public LoginUser(long id, String username, String nickname, int roleId) {
        this.id = id;
        this.username = username;
        this.nickname = nickname;
        this.roleId = roleId;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public int getRoleId() {
        return roleId;
    }
}
