<#import "/admin/layout.ftlh" as layout>
<#assign editing = editingSite.id??>
<@layout.page title=editing?then("修改站点", "新增站点") active="site"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": "/admin/site"}, {"name": (editing?then("修改站点", "新增站点")), "url": ""}]>
<#if editing && !domainFixed>
<div class="alert alert-error">这个站点还没有域名，请先填写域名并保存。</div>
</#if>
<div class="panel">
    <form class="form" method="post" action="${rc.contextPath}/admin/site/save">
        <#if editing>
        <input type="hidden" name="id" value="${editingSite.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="name">站点名称</label>
            <input class="form-input" id="name" name="name" type="text" value="${editingSite.name!}" maxlength="100" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="domain">域名</label>
            <#if domainFixed>
            <input class="form-input" id="domain" type="text" value="${editingSite.domain}" disabled>
            <#else>
            <input class="form-input" id="domain" name="domain" type="text" value="${editingSite.domain!}" maxlength="50" required>
            </#if>
        </div>
        <div class="form-row">
            <label class="form-label" for="title">首页标题</label>
            <input class="form-input" id="title" name="title" type="text" value="${editingSite.title!}" maxlength="200">
        </div>
        <div class="form-row">
            <label class="form-label" for="keywords">搜索关键词</label>
            <input class="form-input" id="keywords" name="keywords" type="text" value="${editingSite.keywords!}" maxlength="300">
        </div>
        <div class="form-row">
            <label class="form-label" for="description">站点简介</label>
            <textarea class="form-textarea" id="description" name="description" maxlength="500">${editingSite.description!}</textarea>
        </div>
        <div class="form-row">
            <label>
                <input type="checkbox" name="enabled" value="true"<#if editingSite.enabled> checked</#if>>
                启用这个站点
            </label>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
            <a class="btn" href="${rc.contextPath}/admin/site">返回</a>
        </div>
    </form>
</div>
</@layout.page>
