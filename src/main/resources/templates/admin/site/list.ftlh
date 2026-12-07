<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/site">
<@layout.page title="站点管理" active="site" crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": ""}]>
<div class="toolbar">
    <a class="btn btn-primary" href="${baseUrl}/new">新增站点</a>
</div>
<table class="table">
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
            <td>${item.name}<#if item.defaultSite> <span class="tag tag-success">默认站点</span></#if><#if item.id == currentSiteId> <span class="tag tag-primary">当前站点</span></#if></td>
            <td><#if item.domain??>${item.domain}<#else><span class="tag">暂无域名</span></#if></td>
            <td>${item.categoryCount}</td>
            <td><span class="tag<#if item.enabled> tag-success</#if>">${item.enabled?then("启用", "停用")}</span></td>
            <td>
                <#if item.domain??>
                <#if httpsDomains?seq_contains(item.domain)><span class="tag tag-success">已开启</span><#else><span class="tag">没开启</span></#if>
                <a href="${baseUrl}/${item.id}/https">证书</a>
                </#if>
            </td>
            <td>
                <#if item.apiKey??>
                <div>密钥：<code>${item.apiKey}</code></div>
                <div class="table-actions">
                    <form method="post" action="${baseUrl}/${item.id}/api-key" onsubmit="return confirm('确定换密钥吗？');">
                        <button type="submit" class="link-button">换密钥</button>
                    </form>
                    <form method="post" action="${baseUrl}/${item.id}/api-key/clear" onsubmit="return confirm('确定关闭这个站点的发布接口吗？');">
                        <button type="submit" class="link-button danger">关闭</button>
                    </form>
                </div>
                <#elseif item.domain??>
                <form method="post" action="${baseUrl}/${item.id}/api-key">
                    <button type="submit" class="link-button">开通（生成密钥）</button>
                </form>
                </#if>
            </td>
            <td class="table-actions">
                <#if item.domain??>
                <a href="${baseUrl}/${item.id}/package/export">导出</a>
                <form class="inline-form" method="post" action="${baseUrl}/${item.id}/package/import" enctype="multipart/form-data" onsubmit="if (confirm('确定导入吗？')) { return true; } this.reset(); return false;">
                    <label class="link-button" for="importFile${item.id}">导入</label>
                    <input class="visually-hidden" id="importFile${item.id}" type="file" name="file" accept=".zip" required onchange="this.form.requestSubmit ? this.form.requestSubmit() : this.form.submit();">
                </form>
                </#if>
                <a href="${baseUrl}/${item.id}/edit">修改</a>
                <#if !item.defaultSite>
                <form method="post" action="${baseUrl}/${item.id}/default" onsubmit="return confirm('确定设为默认站点吗？');">
                    <button type="submit" class="link-button">设为默认站点</button>
                </form>
                </#if>
                <#if item.id != currentSiteId>
                <#if adminSiteUrls[item.id?c]??>
                <a href="${adminSiteUrls[item.id?c]}">进这个站点的后台</a>
                </#if>
                <#if !item.defaultSite>
                <form method="post" action="${baseUrl}/${item.id}/delete" onsubmit="return confirm('确定删除这个站点吗？它生成的页面、上传的图片和附件、样式会一起删掉，不能恢复。');">
                    <button type="submit" class="link-button danger">删除</button>
                </form>
                </#if>
                </#if>
            </td>
        </tr>
        </#list>
    </tbody>
</table>
</@layout.page>
