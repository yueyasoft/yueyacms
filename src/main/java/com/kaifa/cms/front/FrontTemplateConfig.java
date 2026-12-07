package com.kaifa.cms.front;

import org.springframework.context.annotation.Configuration;

/**
 * 把前台模板里能用的标签登记到页面引擎（FreeMarker）上，登记以后每个模板里都能直接用。
 * 以后再加新的模板标签，在这里加一行。
 */
@Configuration
public class FrontTemplateConfig {

    public FrontTemplateConfig(freemarker.template.Configuration freemarker, ContentListDirective contentList) {
        freemarker.setSharedVariable(ContentListDirective.NAME, contentList);
    }
}
