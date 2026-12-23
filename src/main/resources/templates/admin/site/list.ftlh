<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/site">
<@layout.page title="站点管理" active="site" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": ""}]>
<div class="toolbar">
    <a class="layui-btn" href="${baseUrl}/new"><i class="layui-icon layui-icon-add-1"></i> 新增站点</a>
</div>
<#if httpsProblem??>
<div class="alert alert-error">${httpsProblem}</div>
</#if>
<table lay-even class="layui-table">
    <thead>
        <tr>
            <th>编号</th>
            <th>站点名称</th>
            <th>域名</th>
            <th>栏目数</th>
            <th>状态</th>
            <th>https</th>
            <th>发布接口</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list sites as item>
        <tr>
            <td>${item.id}</td>
            <td>${item.name}<#if item.defaultSite> <span class="layui-badge layui-bg-green">默认站点</span></#if><#if item.id == currentSiteId> <span class="layui-badge layui-bg-blue">当前站点</span></#if></td>
            <td><#if item.domain??>${item.domain}<#else><span class="layui-badge-rim">暂无域名</span></#if></td>
            <td>${item.categoryCount}</td>
            <td><span class="<#if item.enabled>layui-badge layui-bg-green<#else>layui-badge-rim</#if>">${item.enabled?then("启用", "停用")}</span></td>
            <td>
                <#if item.domain??>
                <#if httpsExpireDays[item.domain]??>
                <div><span class="layui-badge layui-bg-green">已开启</span> ${httpsExpireDays[item.domain]}</div>
                <div class="table-actions">
                    <form method="post" action="${baseUrl}/${item.id}/https/apply" data-confirm="确定重新申请证书吗？">
                        <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">重新申请</button>
                    </form>
                    <form method="post" action="${baseUrl}/${item.id}/https/delete" data-confirm="确定关闭 https 吗？">
                        <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">关闭</button>
                    </form>
                </div>
                <#else>
                <form method="post" action="${baseUrl}/${item.id}/https/apply">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">申请证书</button>
                </form>
                </#if>
                </#if>
            </td>
            <td>
                <#if item.apiKey??>
                <div>密钥：<code>${item.apiKey}</code></div>
                <div class="table-actions">
                    <form method="post" action="${baseUrl}/${item.id}/api-key" data-confirm="确定换密钥吗？">
                        <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">换密钥</button>
                    </form>
                    <form method="post" action="${baseUrl}/${item.id}/api-key/clear" data-confirm="确定关闭这个站点的发布接口吗？">
                        <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">关闭</button>
                    </form>
                </div>
                <#elseif item.domain??>
                <form method="post" action="${baseUrl}/${item.id}/api-key">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">开通</button>
                </form>
                </#if>
            </td>
            <td class="table-actions">
                <#if item.domain??>
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${baseUrl}/${item.id}/package/export">导出</a>
                <form class="inline-form" method="post" action="${baseUrl}/${item.id}/package/import" enctype="multipart/form-data">
                    <label class="layui-btn layui-btn-xs layui-btn-primary" for="importFile${item.id}">导入</label>
                    <input class="visually-hidden" id="importFile${item.id}" type="file" name="file" accept=".zip" required onchange="this.form.requestSubmit ? this.form.requestSubmit() : this.form.submit();">
                </form>
                </#if>
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${baseUrl}/${item.id}/edit">修改</a>
                <#if !item.defaultSite>
                <form method="post" action="${baseUrl}/${item.id}/default" data-confirm="确定设为默认站点吗？">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-primary">设为默认站点</button>
                </form>
                </#if>
                <#if item.id != currentSiteId>
                <#if adminSiteUrls[item.id?c]??>
                <a class="layui-btn layui-btn-xs layui-btn-primary" href="${adminSiteUrls[item.id?c]}">进入后台</a>
                </#if>
                <#if !item.defaultSite>
                <form method="post" action="${baseUrl}/${item.id}/delete" data-confirm="确定删除这个站点吗？它生成的页面、上传的图片和附件、样式会一起删掉，不能恢复。">
                    <button type="submit" class="layui-btn layui-btn-xs layui-btn-danger">删除</button>
                </form>
                </#if>
                </#if>
            </td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
