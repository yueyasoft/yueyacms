<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/role">
<@layout.page title="角色管理" active="role" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "角色管理", "url": ""}]>
<div class="toolbar">
    <div></div>
    <a class="layui-btn" href="${baseUrl}/new"><i class="layui-icon layui-icon-add-1"></i> 新增角色</a>
</div>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>角色名称</th>
            <th>说明</th>
            <th>账号数</th>
            <th>发布内容</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list roles as role>
        <tr>
            <td>${role.name}</td>
            <td>${role.description!}</td>
            <td>${role.userCount}</td>
            <td><#if role.allModules || !role.needReview>直接上线<#else><span class="layui-badge layui-bg-orange">要审核</span></#if></td>
            <td class="table-actions">
                <#if role.allModules>
                <span class="layui-badge-rim">固定拥有全部菜单，不能修改</span>
                <#else>
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${baseUrl}/${role.id}/edit">修改</a>
                <form method="post" action="${baseUrl}/${role.id}/delete" data-confirm="确定删除这个角色吗？">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
                </#if>
            </td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
