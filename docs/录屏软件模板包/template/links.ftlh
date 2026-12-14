<#-- 友情链接模板。由首页模板（home.ftlh）在最后引入，显示在首页内容的下面、底部的上面。
     links 是后台「友情链接」里设成显示的链接，按排序排好；一条都没有时这一块不显示。
     链接在后台改了以后，要到「生成静态」点「生成首页」才变。 -->
<#if links?has_content>
<section class="section section--soft">
    <div class="container">
        <div class="section-head">
            <h2>友情链接</h2>
        </div>
        <div class="chip-row">
            <#list links as link>
            <a class="chip" href="${link.url}" target="_blank" rel="noopener">${link.name}</a>
            </#list>
        </div>
    </div>
</section>
</#if>
