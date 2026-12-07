<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/site/" + editingSite.id + "/https">
<@layout.page title="https 证书" active="site"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": "/admin/site"}, {"name": "https 证书", "url": ""}]>
<div class="toolbar">
    <a class="btn" href="${rc.contextPath}/admin/site">返回站点管理</a>
</div>
<#if httpsProblem??>
<div class="alert alert-error">${httpsProblem}</div>
</#if>
<div class="panel panel-gap">
    <div class="panel-title">现在的情况</div>
    <#if enabled>
    <p>已开启 https。证书到期日：${expireDay}；证书是给这些名字的：${certNames}</p>
    <form method="post" action="${baseUrl}/delete" onsubmit="return confirm('确定删除证书吗？删除后这个站点只能用 http 访问。');">
        <button type="submit" class="link-button danger">删除证书（关闭 https）</button>
    </form>
    <#else>
    <p>还没有开启 https。</p>
    </#if>
</div>
<div class="panel">
    <div class="panel-title">${enabled?then("换一张证书", "上传证书，开启 https")}</div>
    <form class="form" method="post" action="${baseUrl}" enctype="multipart/form-data">
        <div class="form-row">
            <label class="form-label" for="cert">证书文件</label>
            <input class="form-input" id="cert" type="file" name="cert" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="key">私钥文件</label>
            <input class="form-input" id="key" type="file" name="key" required>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">${enabled?then("换上这张证书", "上传并开启 https")}</button>
        </div>
    </form>
</div>
</@layout.page>
