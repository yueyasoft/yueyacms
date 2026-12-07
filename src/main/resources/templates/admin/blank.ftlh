<#import "/admin/layout.ftlh" as layout>
<@layout.page title=menu.name active=menu.code crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": menu.name, "url": ""}]>
<div class="layui-card">
    <div class="layui-card-body panel-empty">
    <p>"${menu.name}"暂未开放。</p>
    </div>
</div>
</@layout.page>
