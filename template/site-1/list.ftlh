<#-- 栏目模板（默认）。category 是当前栏目，page 是这个栏目里已发布内容的一页 -->
<#import "layout.ftlh" as layout>
<#import "content-list.ftlh" as contentList>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<@layout.breadcrumb category=category />
<h1 class="section-title">${category.name}</h1>
<@contentList.list contents=page.items emptyText="这个栏目还没有发布的内容" />
<#if page.totalPages gt 1>
<@pager.bar page=page url=rc.contextPath + urls.category(category.code) />
</#if>
</@layout.page>
