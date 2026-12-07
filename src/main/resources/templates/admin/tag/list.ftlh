<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<#assign baseUrl = rc.contextPath + "/admin/tag">
<@layout.page title="标签管理" active="tag" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "标签管理", "url": ""}]>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>编号</th>
            <th>标签名称</th>
            <th>内容数</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as tag>
        <tr>
            <td>${tag.id}</td>
            <td>
                <form class="inline-form" method="post" action="${baseUrl}/${tag.id}/rename">
                    <input type="hidden" name="page" value="${page.page}">
                    <input class="layui-input" name="name" type="text" value="${tag.name}" maxlength="30" required>
                    <button type="submit" class="layui-btn layui-btn-sm layui-btn-primary">改名</button>
                </form>
            </td>
            <td>${tag.contentCount}</td>
            <td class="table-actions">
                <form method="post" action="${baseUrl}/${tag.id}/delete" data-confirm="确定删除这个标签吗？内容上打的这个标签会一起去掉，内容本身不受影响。">
                    <input type="hidden" name="page" value="${page.page}">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="4">暂无标签</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl />
</@layout.page>
