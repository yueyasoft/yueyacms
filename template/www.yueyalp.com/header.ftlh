<#-- 页头导航，所有页面共用，由公共外框引入。nav 是导航里的全部栏目，activeId 是高亮的栏目编号 -->
<header class="site-header">
    <div class="container site-header-inner">
        <a class="brand" href="${rc.contextPath}${urls.home()}">
            <img src="${rc.contextPath}/theme/img/logo.png" alt="" width="32" height="32">
            <span>${site.name}</span>
        </a>
        <nav class="site-nav" id="site-nav" aria-label="栏目">
            <a<#if activeId == 0> class="is-active" aria-current="page"</#if> href="${rc.contextPath}${urls.home()}">首页</a>
            <#list nav as item>
            <a<#if item.id == activeId> class="is-active" aria-current="page"</#if> href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a>
            </#list>
            <#-- 源码地址在公共外框（layout.ftlh）最上面填；没填这一项就不出现 -->
            <#if githubUrl?has_content>
            <a class="nav-source" href="${githubUrl}" target="_blank" rel="noopener"><i class="icon icon-github"></i>GitHub 源码</a>
            </#if>
        </nav>
        <div class="header-actions">
            <#if githubUrl?has_content>
            <a class="header-source" href="${githubUrl}" target="_blank" rel="noopener">
                <i class="icon icon-github"></i>
                <span>源码</span>
            </a>
            </#if>
            <#-- 右边的下载按钮固定指向"下载"栏目（代号 xiazai） -->
            <a class="btn btn-primary btn-sm" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
        </div>
        <button class="nav-toggle" type="button" aria-label="打开菜单" aria-expanded="false" aria-controls="site-nav">
            <i class="icon icon-menu"></i>
            <i class="icon icon-x"></i>
        </button>
    </div>
</header>
