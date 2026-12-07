<#-- 找不到页面时显示的模板。后台「生成静态」点「生成404页面」时生成成 404.html，访客打开不存在的网址就看到它；改了以后要重新生成才变。
     这一页会出现在任何网址下，所以里面的链接、图片都要从 / 开头写起 -->
<#import "layout.ftlh" as layout>
<@layout.page title="页面不存在">
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">404 · NOT FOUND</p>
        <h1>页面不存在</h1>
        <p>这个网址下没有内容，可能已经被删除，或者网址写错了。</p>
    </div>
</section>

<div class="container notfound-page">
    <p class="notfound-code">404</p>
    <div class="notfound-actions">
        <a class="btn btn-solid" href="${rc.contextPath}${urls.home()}">回到首页</a>
        <a class="btn btn-ghost" href="${rc.contextPath}${urls.search()}">搜索内容</a>
    </div>
    <ul class="notfound-links">
        <#list nav as item>
        <li><a href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a></li>
        </#list>
    </ul>
</div>
</@layout.page>
