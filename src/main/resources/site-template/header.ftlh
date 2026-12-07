<#-- 页头和导航，所有页面共用，由公共外框（layout.ftlh）引入。
     nav 是导航里要显示的大栏目（每个大栏目的 children 是它的下级栏目）；activeId 是要高亮的栏目编号，0 表示高亮"首页"。
     大栏目有下级栏目时，鼠标移上去弹出下级栏目；手机上不弹，下级栏目在大栏目页上列出来 -->
<header class="site-header">
    <div class="container site-header-inner">
        <a class="site-name" href="${rc.contextPath}${urls.home()}">${site.name}</a>
        <nav class="site-nav">
            <a<#if activeId == 0> class="active"</#if> href="${rc.contextPath}${urls.home()}">首页</a>
            <#list nav as item>
            <#if item.children?has_content>
            <div class="nav-item">
                <a<#if item.id == activeId> class="active"</#if> href="${rc.contextPath}${urls.category(item)}">${item.name}</a>
                <div class="nav-drop">
                    <#list item.children as child>
                    <a href="${rc.contextPath}${urls.category(child)}">${child.name}</a>
                    </#list>
                </div>
            </div>
            <#else>
            <a<#if item.id == activeId> class="active"</#if> href="${rc.contextPath}${urls.category(item)}">${item.name}</a>
            </#if>
            </#list>
        </nav>
    </div>
</header>
