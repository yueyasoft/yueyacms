<#import "/admin/layout.ftlh" as layout>
<#assign editing = user.id??>
<#assign self = editing && user.id == loginUser.id>
<@layout.page title=editing?then("修改账号", "新增账号") active="user"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "用户管理", "url": "/admin/user"}, {"name": (editing?then("修改账号", "新增账号")), "url": ""}]>
<div class="panel">
    <form class="form" method="post" action="${rc.contextPath}/admin/user/save" autocomplete="off">
        <#if editing>
        <input type="hidden" name="id" value="${user.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="username">登录账号</label>
            <#if editing>
            <input class="form-input" id="username" type="text" value="${user.username!}" disabled>
            <#else>
            <input class="form-input" id="username" name="username" type="text" value="${user.username!}" maxlength="50" required>
            </#if>
        </div>
        <div class="form-row">
            <label class="form-label" for="nickname">显示名称</label>
            <input class="form-input" id="nickname" name="nickname" type="text" value="${user.nickname!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="roleId">角色</label>
            <select class="form-select" id="roleId" name="roleId" required>
                <#list roles as role>
                <option value="${role.id}"<#if user.roleId?? && role.id == user.roleId> selected</#if>>${role.name}</option>
                </#list>
            </select>
        </div>
        <div class="form-row">
            <label class="form-label" for="password">${editing?then("重设密码", "密码")}</label>
            <input class="form-input" id="password" name="password" type="password" autocomplete="new-password" minlength="6"<#if !editing> required</#if>>
        </div>
        <div class="form-row">
            <label>
                <input type="checkbox" name="enabled" value="true"<#if user.enabled> checked</#if>>
                启用这个账号
            </label>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
            <a class="btn" href="${rc.contextPath}/admin/user">返回</a>
        </div>
    </form>
</div>
</@layout.page>
