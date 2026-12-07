<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/link">
<@layout.page title="友情链接" active="link" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "友情链接", "url": ""}]>
<div class="toolbar">
    <a class="btn btn-primary" href="${baseUrl}/new">新增友情链接</a>
</div>
<table class="table">
    <thead>
        <tr>
            <th>排序</th>
            <th>网站名称</th>
            <th>网址</th>
            <th>是否显示</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list links as link>
        <tr>
            <td>${link.sort?c}</td>
            <td>${link.name}</td>
            <td><a href="${link.url}" target="_blank" rel="noopener noreferrer">${link.url}</a></td>
            <td>${link.visible?then("显示", "不显示")}</td>
            <td class="table-actions">
                <a href="${baseUrl}/${link.id?c}/edit">修改</a>
                <form method="post" action="${baseUrl}/${link.id?c}/delete" onsubmit="return confirm('确定删除这条友情链接吗？');">
                    <button type="submit" class="link-button danger">删除</button>
                </form>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="5">暂无友情链接</td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
