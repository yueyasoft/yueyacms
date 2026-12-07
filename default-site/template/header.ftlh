<#-- 页头导航，所有页面共用，由公共外框引入。nav 是导航里的全部栏目，activeId 是高亮的栏目编号 -->
<header class="site-header">
    <div class="container header-inner">
        <a class="brand" href="${rc.contextPath}${urls.home()}">
            <svg class="brand-mark" viewBox="0 0 24 24" aria-hidden="true"><path d="M20.5 14.6A9 9 0 019.4 3.5a9 9 0 1011.1 11.1z"/></svg>
            <span class="brand-name">${site.name}</span>
        </a>
        <nav class="site-nav">
            <a<#if activeId == 0> class="active"</#if> href="${rc.contextPath}${urls.home()}">首页</a>
            <#list nav as item>
            <a<#if item.id == activeId> class="active"</#if> href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a>
            </#list>
        </nav>
        <div class="header-actions">
            <#-- GitHub 地址在公共外框（layout.ftlh）最上面填 -->
            <#if githubUrl?has_content>
            <a class="header-link" href="${githubUrl}" target="_blank" rel="noopener">GitHub</a>
            </#if>
            <#-- 右边的下载按钮固定指向"下载"栏目（代号 xiazai） -->
            <a class="btn btn-solid" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
        </div>
    </div>
</header>
