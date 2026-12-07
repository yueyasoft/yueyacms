<#-- 首页。contents 是全站各栏目里最新发布的内容 -->
<#import "layout.ftlh" as layout>
<#import "content-list.ftlh" as contentList>
<@layout.page title=site.title!"">
<h1 class="section-title">最新内容</h1>
<@contentList.list contents=contents emptyText="还没有发布的内容" />
</@layout.page>
