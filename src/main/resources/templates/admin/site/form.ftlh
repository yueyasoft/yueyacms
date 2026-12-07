<#import "/admin/layout.ftlh" as layout>
<#assign editing = editingSite.id??>
<@layout.page title=editing?then("修改站点", "新增站点") active="site"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": "/admin/site"}, {"name": (editing?then("修改站点", "新增站点")), "url": ""}]>
<#if editing && !domainFixed>
<div class="alert alert-error">这个站点还没有域名，请先填写域名并保存。</div>
</#if>
<div class="layui-card">
    <div class="layui-card-header">${editing?then("修改站点", "新增站点")}</div>
    <div class="layui-card-body">
    <form class="form layui-form" method="post" action="${rc.contextPath}/admin/site/save">
        <#if editing>
        <input type="hidden" name="id" value="${editingSite.id}">
        </#if>
        <div class="form-row">
            <label class="form-label" for="name">站点名称</label>
            <input class="layui-input" id="name" name="name" type="text" value="${editingSite.name!}" maxlength="100" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="domain">域名</label>
            <#if domainFixed>
            <input class="layui-input" id="domain" type="text" value="${editingSite.domain}" disabled>
            <#else>
            <input class="layui-input" id="domain" name="domain" type="text" value="${editingSite.domain!}" maxlength="50" required>
            </#if>
        </div>
        <div class="form-row">
            <label class="form-label" for="title">首页标题</label>
            <input class="layui-input" id="title" name="title" type="text" value="${editingSite.title!}" maxlength="200">
        </div>
        <div class="form-row">
            <label class="form-label" for="keywords">搜索关键词</label>
            <input class="layui-input" id="keywords" name="keywords" type="text" value="${editingSite.keywords!}" maxlength="300">
        </div>
        <div class="form-row">
            <label class="form-label" for="description">站点简介</label>
            <textarea class="layui-textarea" id="description" name="description" maxlength="500">${editingSite.description!}</textarea>
        </div>
        <div class="form-row">
            <input type="checkbox" name="enabled" value="true" title="启用这个站点"<#if editingSite.enabled> checked</#if>>
        </div>
        <div class="form-actions">
            <button type="submit" class="layui-btn">保存</button>
            <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/site"><i class="layui-icon layui-icon-left"></i> 返回</a>
        </div>
    </form>
    </div>
</div>
</@layout.page>
