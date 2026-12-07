package com.kaifa.cms.admin.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标在后台控制器上，表示必须拥有指定菜单的权限才能访问。
 */
@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireMenu {

    /** 菜单代号，和 AdminMenuRegistry 里登记的一致 */
    String value();
}
