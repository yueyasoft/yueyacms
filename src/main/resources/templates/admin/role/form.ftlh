<#import "/admin/layout.ftlh" as layout>
<@layout.page title=(role.id??)?then("修改角色", "新增角色") active="role"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "角色管理", "url": "/admin/role"}, {"name": ((role.id??)?then("修改角色", "新增角色")), "url": ""}]>
<div class="panel">
    <form class="form" method="post" action="${rc.contextPath}/admin/role/save">
        <#if role.id??>
        <input type="hidden" name="id" value="${role.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="name">角色名称</label>
            <input class="form-input" id="name" name="name" type="text" value="${role.name!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="description">说明</label>
            <input class="form-input" id="description" name="description" type="text" value="${role.description!}" maxlength="200">
        </div>
        <div class="form-row">
            <div class="form-label">能使用的菜单</div>
            <#list groups as group>
            <div class="check-group">
                <span class="check-group-title">${group.name}</span>
                <#list group.children as menu>
                <label>
                    <input type="checkbox" name="moduleCodes" value="${menu.code}"<#if checkedCodes?seq_contains(menu.code)> checked</#if>>
                    ${menu.name}
                </label>
                </#list>
            </div>
            </#list>
        </div>
        <div class="form-row">
            <div class="form-label">发布内容</div>
            <label>
                <input type="checkbox" name="needReview" value="true"<#if role.needReview> checked</#if>>
                这个角色发布的内容要审核后才上线
            </label>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
            <a class="btn" href="${rc.contextPath}/admin/role">返回</a>
        </div>
    </form>
</div>
</@layout.page>
