<#-- 新闻资讯（文章栏目）的内容模板：category 是当前栏目，content 是这篇文章，tags 是它的标签，
     previous、next 是上一篇、下一篇。页面靠后的"最新文章"由公共外框（layout.ftlh）显示，正在看的这一篇不在里面 -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>
<#-- 关键词没填就用文章的标签，描述没填就取正文前 100 个字 -->
<#assign pageKeywords = content.keywords?has_content?then(content.keywords, tags?map(tag -> tag.name)?join(","))>
<#assign pageDescription = content.description?has_content?then(content.description, layout.plainText(content.fields.body!""))>
<@layout.page title=content.title keywords=pageKeywords description=pageDescription activeId=category.id>
<div class="container post-layout">
<article class="post-page">
    <header class="post-head">
        <h1>${content.title}</h1>
        <div class="post-meta">
            <span>${content.publishAtText}</span>
            <#if content.author??><span>${content.author}</span></#if>
            <span>浏览 <@extra.views content=content /></span>
        </div>
    </header>
    <div class="post-body">
        <#if content.subtitle??>
        <p class="post-lead">${content.subtitle}</p>
        </#if>
        <#-- 正文是带排版的填写项目，保存和显示前都过滤过危险代码，这里原样输出 -->
        <#if content.fields.body??>${content.fields.body?no_esc}</#if>
    </div>
    <@extra.tags tags=tags />
    <@extra.neighbors />
    <p class="post-back">
        <a class="link-arrow" href="${rc.contextPath}${urls.category(category.code)}">返回${category.name}<i class="icon icon-arrow-right"></i></a>
    </p>
</article>
<#-- 右侧热门文章：本栏目浏览量最多的 6 篇（有缩略图的），正在看的这一篇不在里面 -->
<@contentList category="xinwen" order="hot" count=6 coverOnly=true ; items>
<#if items?has_content>
<aside class="post-side">
    <section class="side-box">
        <h2 class="side-title">热门文章</h2>
        <ul class="hot-list">
            <#list items as item>
            <li>
                <a class="hot-item" href="${rc.contextPath}${urls.content(item)}" title="${item.title}">
                    <span class="hot-img"><#if item.cover??><img src="${rc.contextPath}${item.cover}" alt="" loading="lazy"></#if></span>
                    <span class="hot-title">${item.title}</span>
                </a>
            </li>
            </#list>
        </ul>
    </section>
</aside>
</#if>
</@contentList>
</div>
</@layout.page>
