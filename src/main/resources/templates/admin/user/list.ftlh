<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/user">
<@layout.page title="用户管理" active="user" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "用户管理", "url": ""}]>
<div class="toolbar">
    <div></div>
    <a class="btn btn-primary" href="${baseUrl}/new">新增账号</a>
</div>
<table class="table">
    <thead>
        <tr>
            <th>登录账号</th>
            <th>显示名称</th>
            <th>角色</th>
            <th>状态</th>
            <th>最近登录</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list users as user>
        <tr>
            <td>${user.username}<#if user.id == loginUser.id> <span class="tag tag-primary">我自己</span></#if></td>
            <td>${user.nickname}</td>
            <td>${user.roleName!"（角色已删除）"}</td>
            <td><span class="tag<#if user.enabled> tag-success</#if>">${user.enabled?then("启用", "停用")}</span></td>
            <td>${user.lastLoginAtText}</td>
            <td class="table-actions">
                <a href="${baseUrl}/${user.id}/edit">修改</a>
                <#if user.id != loginUser.id>
                <form method="post" action="${baseUrl}/${user.id}/delete" onsubmit="return confirm('确定删除这个账号吗？删除后不能恢复。');">
                    <button type="submit" class="link-button danger">删除</button>
                </form>
                </#if>
            </td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
