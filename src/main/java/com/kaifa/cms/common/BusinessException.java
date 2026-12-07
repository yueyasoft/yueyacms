package com.kaifa.cms.common;

/**
 * 操作不符合规则时抛出，里面的文字会直接显示给用户看。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
