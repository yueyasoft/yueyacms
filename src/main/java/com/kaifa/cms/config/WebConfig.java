package com.kaifa.cms.config;

import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;

import com.kaifa.cms.admin.auth.AdminAuthInterceptor;
import com.kaifa.cms.front.StaticFileHandler;

/**
 * 网页请求的总设置：后台地址全部要先过登录检查，登录页和登录页上的验证码图除外。
 * 一个网址由谁处理，按这个顺序找：程序自己的地址（后台、接口、搜索、计数）→ 程序自带的后台样式和脚本 →
 * 其余全部交给 StaticFileHandler 到站点的静态文件夹里找文件。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** 打在程序包里的 static/assets 下面的文件夹。新加一个文件夹要在这里添上 */
    private static final List<String> BUNDLED_ASSET_FOLDERS = List.of("admin", "ace", "layui", "wangeditor", "tus",
            "echarts");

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

    /**
     * 程序自带的后台样式、脚本（打在程序包里的那几个文件夹）。每次用之前都让浏览器先问一句变了没有，
     * 没变就接着用它存的那份；不这样的话，程序更新以后浏览器还拿旧的样式配新的页面，页面会乱
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        for (String folder : BUNDLED_ASSET_FOLDERS) {
            registry.addResourceHandler("/assets/" + folder + "/**")
                    .addResourceLocations("classpath:/static/assets/" + folder + "/")
                    .setCacheControl(CacheControl.noCache());
        }
    }

    /** 前面都不管的网址，全部交给 StaticFileHandler 到站点的静态文件夹里找文件 */
    @Bean
    public SimpleUrlHandlerMapping staticFileMapping(StaticFileHandler handler) {
        return new SimpleUrlHandlerMapping(Map.of("/**", handler), Ordered.LOWEST_PRECEDENCE);
    }
}
