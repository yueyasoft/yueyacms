<#-- 友情链接模板。由首页模板（home.ftlh）在最后引入，所以显示在首页内容的下面、底部的上面。
     links 是本站在后台「友情链接」里设成显示的链接，按排序排好；一条都没有时这一块不显示。
     链接在后台改了以后，要到「生成静态」点「生成首页」才变。 -->
<#if links?has_content>
<section class="friend-links">
    <div class="container friend-links-inner">
        <span class="friend-links-title">友情链接</span>
        <#list links as link>
        <a href="${link.url}" target="_blank" rel="noopener">${link.name}</a>
        </#list>
    </div>
</section>
</#if>
