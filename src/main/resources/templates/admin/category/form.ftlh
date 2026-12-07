<#import "/admin/layout.ftlh" as layout>
<#assign pageName = (category.id??)?then("编辑栏目", "新增栏目")>
<@layout.page title=pageName active="category"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "栏目管理", "url": "/admin/category"}, {"name": pageName, "url": ""}]>
<div class="panel">
    <#include "form-body.ftlh">
</div>
<script src="${rc.contextPath}/assets/admin/category-form.js"></script>
</@layout.page>
