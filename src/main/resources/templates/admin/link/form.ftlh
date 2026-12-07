<#import "/admin/layout.ftlh" as layout>
<#assign editing = link.id??>
<@layout.page title=editing?then("修改友情链接", "新增友情链接") active="link"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "友情链接", "url": "/admin/link"}, {"name": (editing?then("修改友情链接", "新增友情链接")), "url": ""}]>
<div class="panel">
    <form class="form" method="post" action="${rc.contextPath}/admin/link/save">
        <#if editing>
        <input type="hidden" name="id" value="${link.id?c}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="name">网站名称</label>
            <input class="form-input" id="name" name="name" type="text" value="${link.name!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="url">网址</label>
            <input class="form-input" id="url" name="url" type="text" value="${link.url!}" maxlength="300" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="sort">排序</label>
            <input class="form-input" id="sort" name="sort" type="number" value="${link.sort?c}">
        </div>
        <div class="form-row">
            <label>
                <input type="checkbox" name="visible" value="true"<#if link.visible> checked</#if>>
                在网站上显示
            </label>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
            <a class="btn" href="${rc.contextPath}/admin/link">返回</a>
        </div>
    </form>
</div>
</@layout.page>
