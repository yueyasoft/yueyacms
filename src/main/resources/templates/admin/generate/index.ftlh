<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/generate">

<#-- 上面一排的一个按钮：点了提交到 baseUrl/path -->
<#macro siteAction path label>
<form method="post" action="${baseUrl}/${path}">
    <button type="submit" class="layui-btn layui-btn-primary">${label}</button>
</form>
</#macro>

<#-- 表格里一个栏目的操作：样子是文字链接，和内容列表里的一样 -->
<#macro categoryAction category path label>
<form method="post" action="${baseUrl}/category/${category.id}/${path}">
    <button type="submit" class="row-link">${label}</button>
</form>
</#macro>

<@layout.page title="生成静态" active="generate" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "生成静态", "url": ""}]>
<#-- 照内容列表排在一张卡片里：第一行是整站的几个生成按钮，下面是进度，再下面是栏目表格 -->
<div class="layui-card list-card">
    <div class="generate-actions">
        <@siteAction path="home" label="生成首页" />
        <@siteAction path="categories" label="生成栏目" />
        <@siteAction path="contents" label="生成内容" />
        <@siteAction path="tags" label="生成标签" />
        <@siteAction path="not-found" label="生成404页面" />
        <@siteAction path="sitemap" label="生成地图" />
    </div>
    <#-- 进度和结果，由脚本填进去。data-status-url 是脚本来问进度的地址。
         正在生成时显示进度条，做完以后只剩一行字，有出错的才把清单列出来（见 generate.js） -->
    <div class="generate-status" id="generateStatus" data-status-url="${baseUrl}/status"<#if !status.exists> hidden</#if>>
        <div class="generate-status-text" data-role="text"></div>
        <div class="layui-progress generate-bar" data-role="progress" hidden><div class="layui-progress-bar" data-role="bar"></div></div>
        <ul class="generate-errors" data-role="errors"></ul>
    </div>
    <table lay-even lay-skin="line" class="layui-table">
        <thead>
            <tr>
                <th>栏目名称</th>
                <th>网址</th>
                <th>每页条数</th>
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
                    <@categoryAction category=category path="pages" label="栏目页" />
                    <@categoryAction category=category path="contents" label="内容页" />
                </td>
            </tr>
            <#else>
            <tr>
                <td class="table-empty" colspan="4">暂无栏目</td>
            </tr>
            </#list>
        </tbody>
    </table>
</div>
<script src="${rc.contextPath}/assets/admin/generate.js"></script>
</@layout.page>
