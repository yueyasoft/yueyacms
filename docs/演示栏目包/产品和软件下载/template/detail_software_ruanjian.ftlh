<#-- 软件下载（软件下载栏目）的内容模板，照华军软件园、腾讯软件中心排：
     顶部信息卡：图标、名称、版本，几格信息（大小、语言、授权、运行环境、开发商、更新时间、官方网站），一排下载按钮（有提取码写在旁边）；
     中间是软件截图，一行排开，可以左右划；下面是选项卡：软件介绍、更新说明、安装说明，哪项没填就没有那一页。
     category 是所属栏目，content 是这个软件，fieldViews 是逐项的字段，tags 是标签，previous、next 是上一个、下一个。
     字段的名称用栏目里设的（view.field.name），后台改了名字这里跟着变。样式在 theme/software.css -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>

<#-- 下面选项卡里的几页：软件介绍、更新说明、安装说明，没填的不要 -->
<#assign panels = []>
<#list ["intro", "changelog", "install_guide"] as code>
<#if extra.filled(fieldViews, code)>
<#assign panels = panels + [extra.field(fieldViews, code)]>
</#if>
</#list>

<@layout.page title=content.title keywords=content.keywords!"" description=content.description!"" activeId=category.id css="software.css">
<@layout.breadcrumb category=category linkCategory=true />
<div class="container sw-detail">
    <section class="sw-card">
        <div class="sw-card-head">
            <div class="sw-icon sw-icon-large">
                <#if content.cover??>
                <img src="${rc.contextPath}${content.cover}" alt="${content.title}">
                </#if>
            </div>
            <div>
                <h1 class="sw-title">
                    ${content.title}
                    <#if content.fields.version?has_content>
                    <span class="sw-version">${content.fields.version}</span>
                    </#if>
                </h1>
                <#if content.subtitle??>
                <p class="sw-subtitle">${content.subtitle}</p>
                </#if>
            </div>
        </div>

        <dl class="sw-facts">
            <#list ["file_size", "language", "license", "platform", "developer", "update_date"] as code>
            <#if extra.filled(fieldViews, code)>
            <#assign view = extra.field(fieldViews, code)>
            <div>
                <dt>${view.field.name}</dt>
                <dd>${view.text}</dd>
            </div>
            </#if>
            </#list>
            <#if extra.filled(fieldViews, "downloads")>
            <div>
                <dt>${extra.field(fieldViews, "downloads").field.name}</dt>
                <dd>${extra.field(fieldViews, "downloads").text}</dd>
            </div>
            </#if>
            <div>
                <dt>浏览</dt>
                <dd><@extra.views content=content /></dd>
            </div>
            <#if extra.filled(fieldViews, "website")>
            <div>
                <dt>${extra.field(fieldViews, "website").field.name}</dt>
                <dd><a href="${extra.field(fieldViews, "website").text}" target="_blank" rel="nofollow noopener">访问</a></dd>
            </div>
            </#if>
        </dl>

        <div class="sw-downloads">
            <#-- 安装包是本站上传的文件；另外几个是下载网址。按钮上的字用字段名称，去掉结尾的"地址"两个字 -->
            <#if extra.filled(fieldViews, "package")>
            <#assign pkg = extra.field(fieldViews, "package")>
            <a class="btn btn-solid" href="${rc.contextPath}${pkg.text}" download>下载${pkg.field.name}</a>
            </#if>
            <#list ["pc_url", "android_url", "ios_url", "backup_url"] as code>
            <#if extra.filled(fieldViews, code)>
            <#assign view = extra.field(fieldViews, code)>
            <a class="btn <#if code?is_first && !extra.filled(fieldViews, "package")>btn-solid<#else>btn-ghost</#if>" href="${view.text}" target="_blank" rel="nofollow noopener">${view.field.name?remove_ending("地址")}</a>
            </#if>
            </#list>
            <#if extra.filled(fieldViews, "extract_code")>
            <span class="sw-extract">${extra.field(fieldViews, "extract_code").field.name}：<b>${extra.field(fieldViews, "extract_code").text}</b></span>
            </#if>
        </div>
    </section>

    <#if extra.filled(fieldViews, "screenshots")>
    <section class="sw-shots">
        <h2 class="sw-block-title">${extra.field(fieldViews, "screenshots").field.name}</h2>
        <div class="sw-shots-row">
            <#list extra.field(fieldViews, "screenshots").images as image>
            <a href="${rc.contextPath}${image}" target="_blank"><img src="${rc.contextPath}${image}" alt="" loading="lazy"></a>
            </#list>
        </div>
    </section>
    </#if>

    <#if panels?has_content>
    <#-- 选项卡：一组单选框管着哪一页显示，不用脚本（样式在 theme/tabs.css） -->
    <div class="tabs">
        <#list panels as panel>
        <input class="tabs-radio" type="radio" name="tabs" id="tab-${panel?counter}"<#if panel?is_first> checked</#if>>
        </#list>
        <div class="tabs-head">
            <#list panels as panel>
            <label for="tab-${panel?counter}">${panel.field.name}</label>
            </#list>
        </div>
        <div class="tabs-body">
            <#list panels as panel>
            <div class="tabs-panel tabs-panel-${panel?counter}">
                <#if panel.field.fieldType.name() == "RICHTEXT">
                <#-- 带排版的内容，保存和显示前都过滤过危险代码，所以这里原样输出 -->
                <div class="article-body">${panel.text?no_esc}</div>
                <#else>
                <div class="sw-plain">${panel.text}</div>
                </#if>
            </div>
            </#list>
        </div>
    </div>
    </#if>

    <@extra.tags tags=tags />
    <@extra.neighbors />
    <@extra.related tags=tags />
</div>
</@layout.page>
