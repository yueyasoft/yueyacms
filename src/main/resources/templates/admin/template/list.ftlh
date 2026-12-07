<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/template">
<#assign sharedUrl = rc.contextPath + "/admin/shared-template">
<#-- 一行上"复制""改名"用的小表单：点了先问新名字，填了才提交 -->
<#macro nameAction row path label>
<form method="post" action="${baseUrl}/${path}" onsubmit="var n = prompt('${label}：新模板的名字（小写字母、数字、短横线）'); if (!n) { return false; } this.newName.value = n;">
    <input type="hidden" name="file" value="${row.file()}">
    <input type="hidden" name="newName" value="">
    <button type="submit" class="link-button">${label}</button>
</form>
</#macro>
<@layout.page title="模板管理" active="template" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "模板管理", "url": ""}]>
<#-- 新建：选种类、填名字。内容模板要用栏目类型自己的字段，所以分类型 -->
<form class="toolbar-search tpl-create" method="post" action="${baseUrl}/create">
    <select class="form-select" name="kind" required>
        <#list kindOptions as value, label>
        <option value="${value}">${label}</option>
        </#list>
    </select>
    <input class="form-input" type="text" name="name" maxlength="50" placeholder="名字，如 news" required>
    <button type="submit" class="btn btn-primary">＋ 新建模板</button>
</form>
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
                    <a href="${baseUrl}/edit?file=${row.file()}">编辑</a>
                    <@nameAction row=row path="copy" label="复制" />
                    <@nameAction row=row path="rename" label="改名" />
                    <#if !row.usedBy()?has_content>
                    <form method="post" action="${baseUrl}/delete" onsubmit="return confirm('确定删除模板 ${row.file()} 吗？删除后不能恢复。');">
                        <input type="hidden" name="file" value="${row.file()}">
                        <button type="submit" class="link-button danger">删除</button>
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
<div class="cat-cards">
    <div class="cat-card">
        <div class="cat-card-body">
            <div class="cat-card-head">
                <h2 class="cat-card-title">公用模板</h2>
                <#-- 平时只是一个按钮，点开才出现填名字的输入框 -->
                <details class="new-shared">
                    <summary class="btn btn-outline-primary">＋ 新建公用模板</summary>
                    <form class="inline-form new-shared-form" method="post" action="${sharedUrl}">
                        <input class="form-input" type="text" name="name" maxlength="50" placeholder="名字，如 sidebar" required>
                        <button type="submit" class="btn">新建</button>
                    </form>
                </details>
            </div>
            <div class="cat-links">
                <#list sharedFixed as name, label>
                <a href="${sharedUrl}/${name}">${label}</a>
                </#list>
                <a href="${rc.contextPath}/admin/theme-file">模板图片</a>
                <#list sharedCustom as name>
                <a href="${sharedUrl}/${name}">${name}.ftlh</a>
                </#list>
            </div>
            <#if sharedCustom?has_content>
            <div class="cat-links">
                <#list sharedCustom as name>
                <form method="post" action="${sharedUrl}/${name}/delete" onsubmit="return confirm('确定删除公用模板 ${name}.ftlh 吗？删除后不能恢复。');">
                    <button type="submit" class="link-button danger">删除 ${name}.ftlh</button>
                </form>
                </#list>
            </div>
            </#if>
        </div>
    </div>
</div>
</@layout.page>
