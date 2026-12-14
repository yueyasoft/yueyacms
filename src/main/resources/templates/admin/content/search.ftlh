<#import "/admin/layout.ftlh" as layout>
<#import "/admin/pager.ftlh" as pager>
<#import "/admin/content/search-bar.ftlh" as searchBar>
<#-- 全站内容：所有能发内容的栏目的内容合在一页搜、筛，每条写着是哪个栏目的（见 ContentSearchController）。
     这一页只看、只进修改；发布、删除这些操作到它自己栏目的内容列表里做。排法和栏目的内容列表一样 -->
<@layout.page title="全站内容" active="content"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "内容管理", "url": "/admin/content"}, {"name": "全站内容", "url": ""}]>
<#assign searchUrl = rc.contextPath + "/admin/content/search">
<div class="layui-card list-card">
<@searchBar.head tabs=statusTabs url=searchUrl filter=filter />
<table lay-even lay-skin="line" class="layui-table">
    <thead>
        <tr>
            <th>栏目</th>
            <th>编号</th>
            <th>缩略图</th>
            <th>标题</th>
            <th>状态</th>
            <th>浏览量</th>
            <th>发布时间</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as item>
        <#assign itemUrl = rc.contextPath + "/admin/content/" + item.categoryId?c + "/" + item.id?c>
        <tr>
            <td><a href="${rc.contextPath}/admin/content/${item.categoryId?c}">${item.categoryName}</a></td>
            <td>${item.id}</td>
            <td><#if item.cover??><img class="table-thumb" src="${rc.contextPath}${item.cover}" alt=""></#if></td>
            <td>${item.title}<@searchBar.flags item=item /></td>
            <td><span class="<#if item.published>layui-badge layui-bg-green<#elseif item.pending>layui-badge layui-bg-orange<#else>layui-badge-rim</#if>">${item.statusText}</span></td>
            <td>${item.views}</td>
            <td>${item.publishAtText}</td>
            <td class="table-actions">
                <#if !item.deleted>
                <a class="row-link" href="${itemUrl}/edit">修改</a>
                </#if>
                <a class="row-link" href="${itemUrl}/preview" target="_blank">预览</a>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="8">暂无内容</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=searchUrl query=filter.query />
</div>
</@layout.page>
