<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/category/package">
<#-- 导出栏目：勾要导出的栏目（它们用的模板自动带上），再勾要一起带走的样式文件。全选由 admin.js 处理 -->
<@layout.page title="导出栏目" active="category" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "栏目管理", "url": "/admin/category"}, {"name": "导出栏目", "url": ""}]>
<form class="layui-form" method="post" action="${baseUrl}/export">
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th class="pack-check"><input type="checkbox" lay-filter="checkAll"></th>
                    <th>栏目名称</th>
                    <th>类型</th>
                    <th>网址</th>
                    <th>用的模板</th>
                </tr>
            </thead>
            <tbody>
                <#list categories as category>
                <tr>
                    <td class="pack-check"><input type="checkbox" name="ids" value="${category.id?c}" lay-filter="checkRow"></td>
                    <td><#if category.child><span class="cat-child-mark">└</span></#if><b class="cat-name-title">${category.name}</b></td>
                    <td><#if (category.typeCode!"") == "page">单页<#else>${typeNames[category.typeCode!""]!""}</#if></td>
                    <td class="cat-url">/${category.path}/</td>
                    <td class="pack-files">${category.listTemplate!""}<#if (category.typeCode!"") != "page" && category.detailTemplate??>、${category.detailTemplate}</#if></td>
                </tr>
                <#else>
                <tr>
                    <td class="table-empty" colspan="5">暂无栏目</td>
                </tr>
                </#list>
            </tbody>
        </table>
    </div>

    <h2 class="pack-title">一起带上的样式文件</h2>
    <#if themeFiles?has_content>
    <div class="pack-theme">
        <#list themeFiles as file>
        <input type="checkbox" name="themeFiles" value="${file}" title="${file}">
        </#list>
    </div>
    </#if>

    <div class="form-actions">
        <button type="submit" class="layui-btn"><i class="layui-icon layui-icon-download-circle"></i> 下载栏目包</button>
        <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/category"><i class="layui-icon layui-icon-left"></i> 返回</a>
    </div>
</form>
</@layout.page>
