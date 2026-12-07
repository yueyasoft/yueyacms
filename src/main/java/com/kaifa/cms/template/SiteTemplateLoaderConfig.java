package com.kaifa.cms.template;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.context.annotation.Configuration;

import freemarker.cache.FileTemplateLoader;
import freemarker.cache.MultiTemplateLoader;
import freemarker.cache.TemplateLoader;

/**
 * 让页面引擎（FreeMarker）除了程序自带的模板以外，也能读到硬盘上的模板文件夹（里面每个站点一个子文件夹）。
 * 先找硬盘上的站点模板，找不到再找程序自带的（后台页面、通用的翻页条都是自带的）。
 */
@Configuration
public class SiteTemplateLoaderConfig {

    public SiteTemplateLoaderConfig(freemarker.template.Configuration freemarker, SiteTemplateStore store) {
        try {
            TemplateLoader siteTemplates = new FileTemplateLoader(store.getRoot().toFile());
            TemplateLoader builtIn = freemarker.getTemplateLoader();
            freemarker.setTemplateLoader(new MultiTemplateLoader(new TemplateLoader[] { siteTemplates, builtIn }));
        } catch (IOException e) {
            throw new UncheckedIOException("无法读取模板文件夹：" + store.getRoot(), e);
        }
    }
}
