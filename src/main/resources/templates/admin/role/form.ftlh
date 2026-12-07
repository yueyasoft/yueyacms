<#import "/admin/layout.ftlh" as layout>
<@layout.page title=(role.id??)?then("修改角色", "新增角色") active="role"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "角色管理", "url": "/admin/role"}, {"name": ((role.id??)?then("修改角色", "新增角色")), "url": ""}]>
<div class="layui-card">
    <div class="layui-card-header">${(role.id??)?then("修改角色", "新增角色")}</div>
    <div class="layui-card-body">
    <form class="form layui-form" method="post" action="${rc.contextPath}/admin/role/save">
        <#if role.id??>
        <input type="hidden" name="id" value="${role.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="name">角色名称</label>
            <input class="layui-input" id="name" name="name" type="text" value="${role.name!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="description">说明</label>
            <input class="layui-input" id="description" name="description" type="text" value="${role.description!}" maxlength="200">
        </div>
        <div class="form-row">
            <div class="form-label">能使用的菜单</div>
            <#-- 每个菜单分组一个 Layui 字段集，组名写在框线上 -->
            <#list groups as group>
            <fieldset class="layui-elem-field menu-field">
                <legend>${group.name}</legend>
                <div class="layui-field-box">
                    <#list group.children as menu>
                    <input type="checkbox" name="moduleCodes" value="${menu.code}" title="${menu.name}"<#if checkedCodes?seq_contains(menu.code)> checked</#if>>
                    </#list>
                </div>
            </fieldset>
            </#list>
        </div>
        <div class="form-row">
            <div class="form-label">发布内容</div>
            <input type="checkbox" name="needReview" value="true" title="这个角色发布的内容要审核后才上线"<#if role.needReview> checked</#if>>
        </div>
        <div class="form-actions">
            <button type="submit" class="layui-btn">保存</button>
            <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/role"><i class="layui-icon layui-icon-left"></i> 返回</a>
        </div>
    </form>
    </div>
</div>
</@layout.page>
