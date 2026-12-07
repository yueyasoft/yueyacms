<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/theme-file">
<@layout.page title="模板图片" active="category"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "模板管理", "url": "/admin/template"}, {"name": "模板图片", "url": ""}]>
<div class="toolbar">
    <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/template"><i class="layui-icon layui-icon-left"></i> 返回模板管理</a>
</div>
<div class="layui-card">
    <div class="layui-card-body">
    <form class="inline-form" method="post" action="${baseUrl}/upload" enctype="multipart/form-data">
        <input class="layui-input" type="file" name="file" accept=".png,.jpg,.jpeg,.gif,.webp,.svg,.ico,.woff,.woff2,.ttf" required>
        <button type="submit" class="layui-btn"><i class="layui-icon layui-icon-upload"></i> 上传</button>
    </form>
    </div>
</div>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>预览</th>
            <th>文件</th>
            <th>模板里引用它的写法</th>
            <th>大小</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list files as file>
        <tr>
            <td><#if file.image><a href="${rc.contextPath}${file.url}" target="_blank" title="点击看原图"><img class="table-thumb" src="${rc.contextPath}${file.url}" alt=""></a></#if></td>
            <td><a href="${rc.contextPath}${file.url}" target="_blank">${file.name}</a></td>
            <td><code>${r"${rc.contextPath}"}${file.url}</code></td>
            <td>${file.sizeText}</td>
            <td class="table-actions">
                <#if file.removable>
                <form method="post" action="${baseUrl}/delete" data-confirm="确定删除 ${file.name} 吗？模板里还在用它的话，网站上会显示不出来。">
                    <input type="hidden" name="name" value="${file.name}">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
                </#if>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="5">暂无文件</td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
