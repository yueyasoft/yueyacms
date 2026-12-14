<#import "/admin/layout.ftlh" as layout>
<#import "/admin/pager.ftlh" as pager>
<#import "/admin/content/search-bar.ftlh" as searchBar>

<#-- 做完操作要回到原来那一页、原来的搜索条件，所以每个操作的表单里都带着它们 -->
<#macro keepPlace>
    <input type="hidden" name="page" value="${page.page}">
    <#if filter.keyword??><input type="hidden" name="keyword" value="${filter.keyword}"></#if>
    <#if filter.status??><input type="hidden" name="status" value="${filter.status}"></#if>
</#macro>

<#-- 列表里的一个操作：样子是文字链接，点了以后提交到 baseUrl/内容编号/path，做完回到当前页 -->
<#macro action item path label danger=false confirmText="">
<form method="post" action="${baseUrl}/${item.id}/${path}"<#if confirmText?has_content> data-confirm="${confirmText}"</#if>>
    <@keepPlace />
    <button type="submit" class="row-link<#if danger> row-link-danger</#if>">${label}</button>
</form>
</#macro>

<#-- 批量操作里直接摆出来的按钮；一条都没勾时是灰的，勾了才能点（见 content-list.js） -->
<#macro batchButton item>
<button type="submit" name="action" value="${item.code}" class="layui-btn layui-btn-sm layui-btn-primary layui-btn-disabled<#if item.danger> layui-border-red</#if>" data-batch-button disabled<#if item.confirmText??> data-confirm="${item.confirmText}"</#if>>${item.labelFor(needReview)}</button>
</#macro>

<#-- 面包屑最后一级是正在看的栏目；一个能发内容的栏目都没有时只到"内容管理" -->
<#assign crumbs = [{"name": "后台首页", "url": "/admin"}]>
<#if category??>
<#assign crumbs = crumbs + [{"name": "内容管理", "url": "/admin/content"}, {"name": category.name, "url": ""}]>
<#else>
<#assign crumbs = crumbs + [{"name": "内容管理", "url": ""}]>
</#if>
<@layout.page title=category???then(category.name, "内容管理") active="content" crumbs=crumbs>
<#if categories?size == 0>
<div class="layui-card"><div class="layui-card-body panel-empty">暂无栏目</div></div>
<#else>
<#-- 每个栏目的内容在它自己的表里，所以先在左侧菜单"内容管理"下面选栏目，再看这个栏目的内容 -->
<#if !category??>
<div class="layui-card"><div class="layui-card-body panel-empty">暂无内容</div></div>
<#else>
<#assign baseUrl = rc.contextPath + "/admin/content/" + category.id>
<#-- 照 layuiAdmin 的列表页排在一张卡片里；上面两行照 WordPress：第一行状态页签、搜索框、新增，第二行批量操作 -->
<div class="layui-card list-card">
<@searchBar.head tabs=statusTabs url=baseUrl filter=filter>
    <a class="layui-btn" href="${baseUrl}/new"><i class="layui-icon layui-icon-add-1"></i> 新增内容</a>
</@searchBar.head>
<#-- 批量操作的表单。勾选框在下面的表格里，用 form="batchForm" 归到这个表单：表格每一行里还有自己的小表单，表单不能套表单。
     照 WordPress 的办法把不常用的收起来：发布、下线、删除直接摆着，别的都在"更多"里。
     "更多"里的每一项对应一个不显示的提交按钮（data-batch-more 是它在下拉菜单里的名字），选了哪项就点哪个；
     回收站里只有恢复、彻底删除两个，都直接摆着 -->
<#assign mainCodes = ["publish", "offline", "delete"]>
<#assign moreActions = batchActions?filter(item -> !filter.recycleBin && !mainCodes?seq_contains(item.code))>
<form class="batch-bar" id="batchForm" method="post" action="${baseUrl}/batch" data-need-checked>
    <@keepPlace />
    <span class="batch-count" id="batchCount" hidden>已选 <b>0</b> 条</span>
    <#list batchActions as item>
    <#if filter.recycleBin || mainCodes?seq_contains(item.code)>
    <@batchButton item=item />
    </#if>
    </#list>
    <#if moreActions?has_content || moveTargets?has_content>
    <button type="button" class="layui-btn layui-btn-sm layui-btn-primary layui-btn-disabled" id="batchMore" data-batch-button disabled>更多 <i class="layui-icon layui-icon-down"></i></button>
    <#list moreActions as item>
    <button type="submit" name="action" value="${item.code}" data-batch-more="${item.labelFor(needReview)}" hidden<#if item.confirmText??> data-confirm="${item.confirmText}"</#if>></button>
    </#list>
    <#-- 移动到别的栏目：选了以后弹出选目标栏目的弹层 -->
    <#if moveTargets?has_content>
    <button type="button" id="openMoveDialog" data-batch-more="移动到" hidden></button>
    </#if>
    </#if>
</form>
<#-- "移动到"弹层里的内容。每次打开时复制一份放进弹层，勾选的内容编号由 content-list.js 填进去 -->
<#if moveTargets?has_content>
<template id="moveTemplate">
    <form class="layui-form" method="post" action="${baseUrl}/batch">
        <@keepPlace />
        <input type="hidden" name="action" value="move">
        <#list moveTargets as target>
        <div class="move-target-option"><input type="radio" name="moveTo" value="${target.id}" title="${target.name}"></div>
        </#list>
    </form>
</template>
</#if>
<table lay-even lay-skin="line" class="layui-table layui-form">
    <thead>
        <tr>
            <th class="table-check"><input type="checkbox" lay-filter="checkAll"></th>
            <th>编号</th>
            <th>缩略图</th>
            <th>标题</th>
            <th>状态</th>
            <th>浏览量</th>
            <th>发布时间</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as item>
        <tr>
            <td class="table-check"><input type="checkbox" name="ids" value="${item.id}" form="batchForm" lay-filter="checkRow"></td>
            <td>${item.id}</td>
            <td><#if item.cover??><img class="table-thumb" src="${rc.contextPath}${item.cover}" alt=""></#if></td>
            <td>${item.title}<@searchBar.flags item=item /></td>
            <td><span class="<#if item.published>layui-badge layui-bg-green<#elseif item.pending>layui-badge layui-bg-orange<#else>layui-badge-rim</#if>">${item.statusText}</span></td>
            <td>${item.views}</td>
            <td>${item.publishAtText}</td>
            <td class="table-actions">
                <#-- 回收站里的只能预览、恢复、彻底删除 -->
                <#if item.deleted>
                <a class="row-link" href="${baseUrl}/${item.id}/preview" target="_blank">预览</a>
                <@action item=item path="restore" label="恢复" />
                <@action item=item path="purge" label="彻底删除" danger=true confirmText="确定彻底删除这条内容吗？彻底删除后不能恢复。" />
                <#else>
                <a class="row-link" href="${baseUrl}/${item.id}/edit">修改</a>
                <a class="row-link" href="${baseUrl}/${item.id}/preview" target="_blank">预览</a>
                <#-- 待审核的：不用审核的人能通过、退回；要审核的人已经提交过了，不再显示发布 -->
                <#if item.published>
                <@action item=item path="offline" label="下线" />
                <#elseif item.pending>
                <#if !needReview>
                <@action item=item path="approve" label="通过" />
                <@action item=item path="reject" label="退回" />
                </#if>
                <#else>
                <@action item=item path="publish" label=needReview?then("提交审核", "发布") />
                </#if>
                <@action item=item path="delete" label="删除" danger=true confirmText="确定把这条内容放进回收站吗？" />
                </#if>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="8">暂无内容</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl query=filter.query />
</div>
<script src="${rc.contextPath}/assets/admin/content-list.js"></script>
</#if>
</#if>
</@layout.page>
