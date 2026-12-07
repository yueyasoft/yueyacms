<#-- 内容页上的几个小块，各站点的内容模板都可以用。
     模板开头写 <#import "/common/content-extra.ftlh" as extra>，然后在要显示的地方调用。 -->

<#-- 按字段代号找 fieldViews 里的那一项（有字段名称、文字、图片），找不到返回空字符串。
     自己排版的内容模板用：${extra.field(fieldViews, "price").field.name}；先用 extra.filled 判断有没有填 -->
<#function field views code>
    <#list views as view>
        <#if view.field.code == code>
            <#return view>
        </#if>
    </#list>
    <#return "">
</#function>

<#-- 按字段代号看这一项有没有填东西：<#if extra.filled(fieldViews, "gallery")> -->
<#function filled views code>
    <#local view = field(views, code)>
    <#return view?has_content && view.filled>
</#function>

<#-- 浏览量。先显示生成页面时的数字，页面打开后脚本会去计数并换成最新的数字。content 是当前这条内容 -->
<#macro views content>
<span data-views-url="${rc.contextPath}${urls.hit(content)}">${content.views}</span>
<script src="${rc.contextPath}${urls.viewsScript()}" defer></script>
</#macro>

<#-- 这条内容的标签，每个标签链到它的标签页。tags 是标签列表，一个标签都没有时什么都不输出 -->
<#macro tags tags>
<#if tags?size gt 0>
<div class="tag-links">
    <span>标签：</span>
    <#list tags as tag>
    <a href="${rc.contextPath}${urls.tag(tag)}">${tag.name}</a>
    </#list>
</div>
</#if>
</#macro>

<#-- 把栏目自己的填写项目一个一个显示出来，没填的不显示。views 是内容页上的 fieldViews（或栏目页上的 firstFieldViews）。
     想要自己排版就不用它，直接用 content.fields.模板里用的名字 取某一项的值 -->
<#macro fields views>
<#list views as view>
<#if view.filled>
<#local type = view.field.fieldType.name()>
<#if type == "RICHTEXT">
<h2 class="detail-field-title">${view.field.name}</h2>
<#-- 带排版的内容，保存和显示前都过滤过危险代码，所以这里原样输出 -->
<div class="article-body">${view.text?no_esc}</div>
<#elseif type == "TEXTAREA">
<h2 class="detail-field-title">${view.field.name}</h2>
<div class="detail-field-text">${view.text}</div>
<#elseif type == "IMAGE" || type == "IMAGES">
<h2 class="detail-field-title">${view.field.name}</h2>
<div class="detail-images">
    <#list view.images as image>
    <img src="${rc.contextPath}${image}" alt="">
    </#list>
</div>
<#elseif type == "FILE">
<div class="detail-field-line">
    <span class="detail-field-name">${view.field.name}：</span><a class="detail-link" href="${rc.contextPath}${view.text}" target="_blank" download>点击下载</a>
</div>
<#elseif type == "URL">
<div class="detail-field-line">
    <span class="detail-field-name">${view.field.name}：</span><a class="detail-link" href="${view.text}" target="_blank" rel="nofollow noopener">${view.text}</a>
</div>
<#else>
<div class="detail-field-line">
    <span class="detail-field-name">${view.field.name}：</span>${view.text}
</div>
</#if>
</#if>
</#list>
</#macro>

<#-- 上一篇、下一篇：本栏目里比这条内容早发的、晚发的离它最近的那一条，没有的那一边写「没有了」。
     用的是内容页上的 previous、next，所以调用时不用传东西：<@extra.neighbors /> -->
<#macro neighbors>
<div class="neighbor-links">
    <div>上一篇：<#if previous??><a href="${rc.contextPath}${urls.content(previous)}">${previous.title}</a><#else>没有了</#if></div>
    <div>下一篇：<#if next??><a href="${rc.contextPath}${urls.content(next)}">${next.title}</a><#else>没有了</#if></div>
</div>
</#macro>

<#-- 一组内容的标题链接。items 是 contentList 取到的内容，title 是这一块上面的小标题；一条都没有时整块不输出 -->
<#macro links title items>
<#if items?size gt 0>
<div class="related-box">
    <h2>${title}</h2>
    <ul>
        <#list items as item>
        <li><a href="${rc.contextPath}${urls.content(item)}">${item.title}</a></li>
        </#list>
    </ul>
</div>
</#if>
</#macro>

<#-- 内容页下面的三块：相关内容（和这条内容有相同标签的）、本栏目最新、随机看看（全站各栏目里随机取）。
     tags 是这条内容的标签。这是用 contentList 调用内容的例子，想要别的组合可以照着写在自己的模板里：
     <@contentList category="栏目代号,栏目代号" order="latest 或 hot 或 random" count=条数 ; items> ... </@contentList>
     category 还可以写 current（当前栏目）、all（全部栏目）、others（除当前栏目以外的）；
     另外能加 sameTags=true（标签相同的）、tag="标签名"、coverOnly=true（只要有缩略图的）、
     recommend=true（只要推荐的）、headline=true（只要头条的）、top=true（只要置顶的）。
     取到的每一条除了标题、副标题、缩略图这些，还带着它所在栏目自己的全部项目，用 item.fields.项目代号 取，
     例如软件下载栏目的 ${item.fields.android_url!}、${item.fields.version!}、${item.fields.file_size!} -->
<#macro related tags>
<div class="related-boxes">
    <#if tags?size gt 0>
    <@contentList category="all" sameTags=true count=6 ; items>
    <@links title="相关内容" items=items />
    </@contentList>
    </#if>
    <@contentList category="current" order="latest" count=6 ; items>
    <@links title="本栏目最新" items=items />
    </@contentList>
    <@contentList category="all" order="random" count=6 ; items>
    <@links title="随机看看" items=items />
    </@contentList>
</div>
</#macro>
