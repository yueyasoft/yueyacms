<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/user">
<@layout.page title="用户管理" active="user" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "用户管理", "url": ""}]>
<div class="toolbar">
    <div></div>
    <a class="layui-btn" href="${baseUrl}/new"><i class="layui-icon layui-icon-add-1"></i> 新增账号</a>
</div>
<table lay-even class="layui-table">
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
            <td>${user.username}<#if user.id == loginUser.id> <span class="layui-badge layui-bg-blue">我自己</span></#if></td>
            <td>${user.nickname}</td>
            <td>${user.roleName!"（角色已删除）"}</td>
            <td><span class="<#if user.enabled>layui-badge layui-bg-green<#else>layui-badge-rim</#if>">${user.enabled?then("启用", "停用")}</span></td>
            <td>${user.lastLoginAtText}</td>
            <td class="table-actions">
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${baseUrl}/${user.id}/edit">修改</a>
                <#if user.id != loginUser.id>
                <form method="post" action="${baseUrl}/${user.id}/delete" data-confirm="确定删除这个账号吗？删除后不能恢复。">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
                </#if>
            </td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
