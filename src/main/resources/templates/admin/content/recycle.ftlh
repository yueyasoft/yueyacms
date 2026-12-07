<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<#assign baseUrl = rc.contextPath + "/admin/content/recycle">
<#-- 列表里的一个操作按钮：对这一条内容恢复或者彻底删除，做完回到当前页 -->
<#macro action item value label danger=false confirmText="">
<form method="post" action="${baseUrl}"<#if confirmText?has_content> data-confirm="${confirmText}"</#if>>
    <input type="hidden" name="page" value="${page.page}">
    <input type="hidden" name="ids" value="${item.categoryId}-${item.id}">
    <input type="hidden" name="action" value="${value}">
    <button type="submit" class="layui-btn layui-btn-xs<#if danger> layui-btn-danger<#else> layui-btn-primary</#if>">${label}</button>
</form>
</#macro>
<@layout.page title="回收站" active="content" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "内容管理", "url": "/admin/content"}, {"name": "回收站", "url": ""}]>
<#-- 批量操作的表单。勾选框在下面的表格里，用 form="batchForm" 归到这个表单：表格每一行里还有自己的小表单，表单不能套表单 -->
<form class="batch-bar" id="batchForm" method="post" action="${baseUrl}" data-need-checked>
    <input type="hidden" name="page" value="${page.page}">
    <span>把勾选的：</span>
    <button type="submit" name="action" value="restore" class="layui-btn layui-btn-sm layui-btn-primary">恢复</button>
    <button type="submit" name="action" value="purge" class="layui-btn layui-btn-sm layui-btn-danger" data-confirm="确定彻底删除勾选的 {count} 条内容吗？彻底删除后不能恢复">彻底删除</button>
</form>
<table lay-even class="layui-table layui-form">
    <thead>
        <tr>
            <th class="table-check"><input type="checkbox" lay-filter="checkAll"></th>
            <th>栏目</th>
            <th>编号</th>
            <th>标题</th>
            <th>放进回收站的时间</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as item>
        <tr>
            <td class="table-check"><input type="checkbox" name="ids" value="${item.categoryId}-${item.id}" form="batchForm" lay-filter="checkRow"></td>
            <td>${item.categoryName}</td>
            <td>${item.id}</td>
            <td>${item.title}</td>
            <td>${item.updatedAtText}</td>
            <td class="table-actions">
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${rc.contextPath}/admin/content/${item.categoryId}/${item.id}/preview" target="_blank">预览</a>
                <@action item=item value="restore" label="恢复" />
                <@action item=item value="purge" label="彻底删除" danger=true confirmText="确定彻底删除这条内容吗？彻底删除后不能恢复。" />
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="6">回收站是空的</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl />
</@layout.page>
