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
            <td>${tag.name}</td>
            <td>${tag.contentCount}</td>
            <td class="table-actions">
                <#-- 点了弹层里填新名字，先填着原来的名字（见 admin.js 的 data-prompt） -->
                <form method="post" action="${baseUrl}/${tag.id}/rename" data-prompt="改名" data-prompt-field="name" data-prompt-value="${tag.name}">
                    <input type="hidden" name="page" value="${page.page}">
                    <input type="hidden" name="name" value="">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">改名</button>
                </form>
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
