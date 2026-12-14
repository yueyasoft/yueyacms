<#-- 找不到页面时显示的模板。后台「生成静态」点「生成404页面」时生成成 404.html，访客打开不存在的网址就看到它。
     这一页会出现在任何网址下，所以里面的链接、图片都要从 / 开头写起 -->
<#import "layout.ftlh" as layout>
<@layout.page title="页面不存在">
<section class="page-hero">
    <div class="container">
        <h1>页面不存在</h1>
        <p>这个网址下没有内容，可能已经被删除，或者网址写错了。</p>
    </div>
</section>
<div class="container plain-page">
    <div class="notfound-actions">
        <a class="btn btn-primary" href="${rc.contextPath}${urls.home()}">回到首页</a>
        <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("gongneng")}">看看功能介绍</a>
    </div>
</div>
</@layout.page>
