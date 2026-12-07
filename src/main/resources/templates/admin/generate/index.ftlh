<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/generate">
<@layout.page title="生成静态" active="generate" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "生成静态", "url": ""}]>

<#-- 进度和结果，由脚本填进去。data-status-url 是脚本来问进度的地址 -->
<div class="layui-card generate-status" id="generateStatus" data-status-url="${baseUrl}/status"<#if !status.exists> hidden</#if>>
    <div class="layui-card-body">
    <div class="generate-status-title" data-role="title"></div>
    <div class="layui-progress layui-progress-big generate-bar"><div class="layui-progress-bar" data-role="bar"><span class="layui-progress-text" data-role="percent"></span></div></div>
    <div class="generate-status-text" data-role="text"></div>
    <ul class="generate-errors" data-role="errors"></ul>
    </div>
</div>

<div class="layui-card">
    <div class="layui-card-body">
    <div class="generate-actions">
        <form method="post" action="${baseUrl}/home">
            <button type="submit" class="layui-btn layui-btn-primary">生成首页</button>
        </form>
        <form method="post" action="${baseUrl}/categories">
            <button type="submit" class="layui-btn layui-btn-primary">生成栏目</button>
        </form>
        <form method="post" action="${baseUrl}/contents">
            <button type="submit" class="layui-btn layui-btn-primary">生成内容</button>
        </form>
        <form method="post" action="${baseUrl}/tags">
            <button type="submit" class="layui-btn layui-btn-primary">生成标签</button>
        </form>
        <form method="post" action="${baseUrl}/not-found">
            <button type="submit" class="layui-btn layui-btn-primary">生成404页面</button>
        </form>
        <form method="post" action="${baseUrl}/sitemap">
            <button type="submit" class="layui-btn layui-btn-primary">生成地图</button>
        </form>
    </div>
    </div>
</div>

<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>栏目名称</th>
            <th>网址</th>
            <th>每页显示几条</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list categories as category>
        <tr>
            <td><#if category.child>└ </#if>${category.name}</td>
            <td>/${category.path}/</td>
            <td>${category.pageSize}</td>
            <td class="table-actions">
                <form method="post" action="${baseUrl}/category/${category.id}/pages">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">生成栏目页</button>
                </form>
                <form method="post" action="${baseUrl}/category/${category.id}/contents">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">生成内容页</button>
                </form>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="4">暂无栏目</td>
        </tr>
        </#list>
    </tbody>
</table>
<script src="${rc.contextPath}/assets/admin/generate.js"></script>
</@layout.page>
