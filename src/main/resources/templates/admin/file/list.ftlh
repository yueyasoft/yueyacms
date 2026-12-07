<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<#assign baseUrl = rc.contextPath + "/admin/file">
<@layout.page title="附件管理" active="file" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "附件管理", "url": ""}]>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>图片或附件</th>
            <th>上传时的文件名</th>
            <th>大小</th>
            <th>上传人</th>
            <th>上传时间</th>
            <th>使用情况</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as file>
        <tr>
            <td>
                <#if file.image>
                <a href="${rc.contextPath}${file.path}" target="_blank" title="点击看原图"><img class="table-thumb" src="${rc.contextPath}${file.path}" alt=""></a>
                <#else>
                <a href="${rc.contextPath}${file.path}" target="_blank">附件</a>
                </#if>
            </td>
            <td>${file.originalName}</td>
            <td>${file.sizeText}</td>
            <td>${file.uploaderName!"（账号已删除）"}</td>
            <td>${file.createdAtText}</td>
            <td>
                <#if file.usedCount gt 0>
                <span class="layui-badge layui-bg-green">${file.usedCount} 条内容在用</span>
                <#else>
                <span class="layui-badge-rim">没有内容在用</span>
                </#if>
            </td>
            <td class="table-actions">
                <#if file.usedCount == 0>
                <form method="post" action="${baseUrl}/${file.id}/delete" data-confirm="确定删除吗？删除后不能恢复。">
                    <input type="hidden" name="page" value="${page.page}">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
                </#if>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="7">暂无文件</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl />
</@layout.page>
