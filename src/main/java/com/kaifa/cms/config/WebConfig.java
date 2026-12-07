package com.kaifa.cms.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.kaifa.cms.admin.auth.AdminAuthInterceptor;

/**
 * 网页请求的总设置：后台地址全部要先过登录检查，登录页和登录页上的验证码图除外。
 * 访客能读到的文件（页面、上传的文件、样式、前台脚本）不在这里设置，都由 StaticFileController 从静态目录里发。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AdminAuthInterceptor adminAuthInterceptor;

    public WebConfig(AdminAuthInterceptor adminAuthInterceptor) {
        this.adminAuthInterceptor = adminAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/admin", "/admin/**")
                .excludePathPatterns("/admin/login", "/admin/login/captcha");
    }
}
