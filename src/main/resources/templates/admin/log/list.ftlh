<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title="操作日志" active="log" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "操作日志", "url": ""}]>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>时间</th>
            <th>操作人</th>
            <th>菜单</th>
            <th>操作</th>
            <th>详情</th>
            <th>来源地址</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as log>
        <tr>
            <td>${log.createdAtText}</td>
            <td>${log.username!}</td>
            <td>${log.moduleName!}</td>
            <td>${log.action}</td>
            <td>${log.detail!}</td>
            <td>${log.ip!}</td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="6">暂无日志</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=rc.contextPath + "/admin/log" />
</@layout.page>
