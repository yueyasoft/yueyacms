package com.kaifa.cms.system.user;

import com.kaifa.cms.common.BusinessException;

/**
 * 核对的密码不对。单独一种，好让调用的地方把它算进输错次数（见 LoginGuard）。
 */
public class WrongPasswordException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public WrongPasswordException(String message) {
        super(message);
    }
}
