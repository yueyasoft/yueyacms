<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/template">
<#assign sharedUrl = rc.contextPath + "/admin/shared-template">
<#-- 一行上"复制""改名"用的小表单：点了先弹层问新名字，填了才提交（见 admin.js 的 data-prompt） -->
<#macro nameAction row path label>
<form method="post" action="${baseUrl}/${path}" data-prompt="${label}" data-prompt-field="newName">
    <input type="hidden" name="file" value="${row.file()}">
    <input type="hidden" name="newName" value="">
    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">${label}</button>
</form>
</#macro>
<@layout.page title="模板管理" active="template" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "模板管理", "url": ""}]>
<#-- 新建：点按钮后在弹层里选模板类型、填名字（见 admin.js 的 data-dialog）。内容模板要用栏目类型自己的字段，所以分类型 -->
<div class="tpl-create">
    <button type="button" class="layui-btn" data-dialog="createTemplateDialog" data-dialog-title="新建模板"><i class="layui-icon layui-icon-add-1"></i> 新建模板</button>
</div>
<template id="createTemplateDialog">
    <form class="layui-form" method="post" action="${baseUrl}/create">
        <div class="form-row">
            <label class="form-label">模板类型</label>
            <select name="kind" required>
                <#list kindOptions as value, label>
                <option value="${value}">${label}</option>
                </#list>
            </select>
        </div>
        <div class="form-row">
            <label class="form-label">名字</label>
            <input class="layui-input" type="text" name="name" maxlength="50" required>
        </div>
    </form>
</template>
<div class="cat-table-wrap">
    <table class="cat-table">
        <thead>
            <tr>
                <th>模板文件</th>
                <th>种类</th>
                <th>哪些栏目在用</th>
                <th>操作</th>
            </tr>
        </thead>
        <tbody>
            <#list rows as row>
            <tr>
                <td><b class="cat-name-title">${row.file()}</b></td>
                <td>${row.kindLabel()}</td>
                <td><#if row.usedBy()?has_content>${row.usedBy()}<#else><span class="tpl-unused">没有栏目在用</span></#if></td>
                <td class="cat-actions">
                    <a class="layui-btn layui-btn-xs layui-btn-primary" href="${baseUrl}/edit?file=${row.file()}">编辑</a>
                    <@nameAction row=row path="copy" label="复制" />
                    <@nameAction row=row path="rename" label="改名" />
                    <#if !row.usedBy()?has_content>
                    <form method="post" action="${baseUrl}/delete" data-confirm="确定删除模板 ${row.file()} 吗？删除后不能恢复。">
                        <input type="hidden" name="file" value="${row.file()}">
                        <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                    </form>
                    </#if>
                </td>
            </tr>
            <#else>
            <tr>
                <td class="table-empty" colspan="4">暂无模板</td>
            </tr>
            </#list>
        </tbody>
    </table>
</div>
<#-- 公用模板：不属于哪个栏目、整个站点共用的模板和样式。sharedFixed 是固定的那几个（名字 → 显示的名称），
     sharedCustom 是自己起名新建的 -->
<div class="layui-card shared-templates">
    <div class="layui-card-header">
        公用模板
        <#-- 点了弹层问名字，填了才提交（见 admin.js 的 data-prompt） -->
        <form class="card-header-action" method="post" action="${sharedUrl}" data-prompt="新建公用模板" data-prompt-field="name">
            <input type="hidden" name="name" value="">
            <button type="submit" class="layui-btn layui-btn-primary layui-btn-sm"><i class="layui-icon layui-icon-add-1"></i> 新建公用模板</button>
        </form>
    </div>
    <div class="layui-card-body">
            <div class="cat-links">
                <#list sharedFixed as name, label>
                <a href="${sharedUrl}/${name}">${label}</a>
                </#list>
                <a href="${rc.contextPath}/admin/theme-file">样式文件</a>
                <#list sharedCustom as name>
                <a href="${sharedUrl}/${name}">${name}.ftlh</a>
                </#list>
            </div>
            <#if sharedCustom?has_content>
            <div class="cat-links">
                <#list sharedCustom as name>
                <form method="post" action="${sharedUrl}/${name}/delete" data-confirm="确定删除公用模板 ${name}.ftlh 吗？删除后不能恢复。">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除 ${name}.ftlh</button>
                </form>
                </#list>
            </div>
            </#if>
    </div>
</div>
</@layout.page>
