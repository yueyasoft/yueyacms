<#import "/admin/layout.ftlh" as layout>
<#assign editing = user.id??>
<#assign self = editing && user.id == loginUser.id>
<@layout.page title=editing?then("修改账号", "新增账号") active="user"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "用户管理", "url": "/admin/user"}, {"name": (editing?then("修改账号", "新增账号")), "url": ""}]>
<div class="layui-card">
    <div class="layui-card-header">${editing?then("修改账号", "新增账号")}</div>
    <div class="layui-card-body">
    <form class="form layui-form" method="post" action="${rc.contextPath}/admin/user/save" autocomplete="off">
        <#if editing>
        <input type="hidden" name="id" value="${user.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="username">登录账号</label>
            <#if editing>
            <input class="layui-input" id="username" type="text" value="${user.username!}" disabled>
            <#else>
            <input class="layui-input" id="username" name="username" type="text" value="${user.username!}" maxlength="50" required>
            </#if>
        </div>
        <div class="form-row">
            <label class="form-label" for="nickname">显示名称</label>
            <input class="layui-input" id="nickname" name="nickname" type="text" value="${user.nickname!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="roleId">角色</label>
            <select class="layui-select" id="roleId" name="roleId" required>
                <#list roles as role>
                <option value="${role.id}"<#if user.roleId?? && role.id == user.roleId> selected</#if>>${role.name}</option>
                </#list>
            </select>
        </div>
        <div class="form-row">
            <label class="form-label" for="password">${editing?then("重设密码", "密码")}</label>
            <input class="layui-input" id="password" name="password" type="password" autocomplete="new-password" minlength="6"<#if !editing> required</#if>>
        </div>
        <div class="form-row">
            <input type="checkbox" name="enabled" value="true" title="启用这个账号"<#if user.enabled> checked</#if>>
        </div>
        <div class="form-actions">
            <button type="submit" class="layui-btn">保存</button>
            <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/user"><i class="layui-icon layui-icon-left"></i> 返回</a>
        </div>
    </form>
    </div>
</div>
</@layout.page>
