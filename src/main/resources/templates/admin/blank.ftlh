<#import "/admin/layout.ftlh" as layout>
<@layout.page title=menu.name active=menu.code crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": menu.name, "url": ""}]>
<div class="panel panel-empty">
    <p>"${menu.name}"暂未开放。</p>
</div>
</@layout.page>
