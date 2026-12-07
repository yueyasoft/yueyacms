<#-- 后台通用外框：顶部栏 + 左侧菜单 + 内容区。各页面用 <@layout.page> 包住自己的内容。
     subtitle 是标题下面那行小字说明，没写就不显示 -->
<#-- 菜单前面那个小图标，按菜单代号给；新加的菜单代号这里没有就给一个圆点 -->
<#macro menuIcon code>
<svg class="menu-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
<#if code == "group-content"><#-- 内容管理：文件夹 -->
<path d="M3.5 7.5a2 2 0 0 1 2-2h4l2 2.5h7a2 2 0 0 1 2 2v7.5a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2z"/>
<#elseif code == "group-site"><#-- 核心：一个带顶栏的窗口 -->
<rect x="3.5" y="4.5" width="17" height="15" rx="2"/><path d="M3.5 9h17"/><path d="M7 6.8h.01M10 6.8h.01"/>
<#elseif code == "group-stat"><#-- 统计：柱子 -->
<path d="M4 20.5h16"/><path d="M7 17V11M12 17V6M17 17v-4"/>
<#elseif code == "stat"><#-- 概况：一条折线 -->
<path d="M3.5 17.5 9 12l4 3.5 7.5-8"/><path d="M15.5 7.5h5v5"/>
<#elseif code == "stat-source"><#-- 来源：指向里面的箭头 -->
<path d="M14 4.5h5.5v15H14"/><path d="M4 12h10M10.5 8.5 14 12l-3.5 3.5"/>
<#elseif code == "stat-page"><#-- 受访页面：一页纸和一只眼 -->
<path d="M6 3.5h8l4 4v13H6z"/><path d="M9 14.5c1-1.8 5-1.8 6 0-1 1.8-5 1.8-6 0z"/>
<#elseif code == "stat-region"><#-- 地区：定位针 -->
<path d="M12 21s-6.5-6.2-6.5-11a6.5 6.5 0 0 1 13 0c0 4.8-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.3"/>
<#elseif code == "stat-spider"><#-- 蜘蛛：身子和腿 -->
<circle cx="12" cy="12.5" r="3.5"/><path d="M8.7 11 4 8.5M8.7 14 4 16.5M15.3 11 20 8.5M15.3 14 20 16.5M12 9V5"/>
<#elseif code == "stat-log"><#-- 访问日志：一张清单 -->
<path d="M6 3.5h12v17H6z"/><path d="M9 8h6M9 12h6M9 16h4"/>
<#elseif code == "group-system"><#-- 系统管理：调节滑块 -->
<path d="M4 7h10M18 7h2M4 17h2M10 17h10"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/>
<#elseif code == "category"><#-- 栏目：四宫格 -->
<rect x="3.5" y="3.5" width="7" height="7" rx="1.6"/><rect x="13.5" y="3.5" width="7" height="7" rx="1.6"/><rect x="3.5" y="13.5" width="7" height="7" rx="1.6"/><rect x="13.5" y="13.5" width="7" height="7" rx="1.6"/>
<#elseif code == "template"><#-- 模板：一张版式图 -->
<rect x="3.5" y="4" width="17" height="16" rx="2"/><path d="M3.5 9h17"/><path d="M9.5 9v11"/>
<#elseif code == "content"><#-- 内容：一页纸 -->
<path d="M7 3.5h7l4 4v13H7z"/><path d="M14 3.5v4h4"/><path d="M10 12h5M10 15.5h5"/>
<#elseif code == "tag"><#-- 标签：吊牌 -->
<path d="M20.5 13 13 20.5 3.5 11V3.5H11z"/><circle cx="7.8" cy="7.8" r="1.3"/>
<#elseif code == "link"><#-- 友情链接：连环 -->
<path d="M9.5 14.5 14.5 9.5"/><path d="M11 7.5 12.8 5.7a3.9 3.9 0 0 1 5.5 5.5L16.5 13"/><path d="M13 16.5 11.2 18.3a3.9 3.9 0 0 1-5.5-5.5L7.5 11"/>
<#elseif code == "generate"><#-- 生成静态：闪电 -->
<path d="M13 2.5 4.5 13.5H11l-1 8L18.5 10.5H12z"/>
<#elseif code == "file"><#-- 附件：回形针 -->
<path d="M20 11.5 12 19.5a5 5 0 0 1-7-7l8.5-8.5a3.3 3.3 0 0 1 4.7 4.7L9.5 17a1.7 1.7 0 0 1-2.4-2.4l7.6-7.6"/>
<#elseif code == "site"><#-- 站点：地球 -->
<circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17"/><path d="M12 3.5c2.3 2.3 3.5 5.2 3.5 8.5s-1.2 6.2-3.5 8.5c-2.3-2.3-3.5-5.2-3.5-8.5S9.7 5.8 12 3.5z"/>
<#elseif code == "user"><#-- 用户：一个人 -->
<circle cx="12" cy="8" r="4"/><path d="M4.5 20.5c.8-3.4 3.8-5.5 7.5-5.5s6.7 2.1 7.5 5.5"/>
<#elseif code == "role"><#-- 角色：两个人 -->
<circle cx="9" cy="8.5" r="3.5"/><path d="M2.5 20c.7-3 3.3-4.8 6.5-4.8s5.8 1.8 6.5 4.8"/><circle cx="17" cy="9.5" r="2.6"/><path d="M16.5 15.4c2.8.2 4.6 1.9 5 4.6"/>
<#elseif code == "log"><#-- 操作日志：一列条目 -->
<path d="M9.5 6h10.5M9.5 12h10.5M9.5 18h10.5"/><circle cx="4.7" cy="6" r="1.1"/><circle cx="4.7" cy="12" r="1.1"/><circle cx="4.7" cy="18" r="1.1"/>
<#else><#-- 认不出的菜单代号：一个圆点 -->
<circle cx="12" cy="12" r="8"/>
</#if>
</svg>
</#macro>
<#-- 能展开的菜单右边的箭头：展开时朝下，收起时朝左（朝左靠样式转过去） -->
<#macro menuArrow>
<svg class="menu-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>
</#macro>
<#-- 左侧"内容管理"下面列的是当前站点能发内容的栏目，点栏目看它的内容。单页栏目不发内容，不列出来。
     正在看的栏目（内容列表、写文章页面上的 category）显示成选中的样子 -->
<#macro categoryMenus menu active>
<#list menuCategories![] as item>
<a class="menu-leaf<#if menu.code == active && category?? && category.id == item.id> active</#if>" href="${rc.contextPath}/admin/content/${item.id}" title="${item.name}"><#if item.child>└ </#if>${item.name}</a>
<#else>
<a class="menu-leaf" href="${rc.contextPath}${menu.path}">暂无栏目</a>
</#list>
<#-- 所有栏目回收站里的内容放在一页看（recycleBin 为真表示现在就在这一页） -->
<a class="menu-leaf<#if menu.code == active && (recycleBin!false)> active</#if>" href="${rc.contextPath}/admin/content/recycle">回收站</a>
</#macro>
<#-- stylesheet：这一页自己还需要的样式文件（assets/admin 下的文件名），没有就不写。
     crumbs：面包屑，从上到下的各级，每级是一个 {"name": "名字", "url": "地址"}；最后一级是当前页，url 留空。
     不写就当没有面包屑 -->
<#macro page title active="" stylesheet="" crumbs=[]>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title} - 网站管理后台</title>
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/admin.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/shell.css">
<#if stylesheet?has_content>
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/${stylesheet}">
</#if>
</head>
<body>
<aside class="sidebar">
    <a class="sidebar-brand" href="${rc.contextPath}/admin">
        <#-- 标志：蓝色的层叠方块 -->
        <svg class="brand-logo" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3 3 7.8l9 4.8 9-4.8z" fill="#7ea2ff"/><path d="m3 12.3 9 4.8 9-4.8" fill="none" stroke="#4d7bfd" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/><path d="m3 16.8 9 4.8 9-4.8" fill="none" stroke="#2f5be0" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>
        <span class="brand-name">网站管理后台</span>
    </a>
    <nav class="sidebar-menu">
        <#-- 一级菜单点一下展开、再点一下收起，展开还是收起由 sidebar.js 照浏览器里的记录摆，这里一律先收着。
             data-current 表示当前页面在这个一级菜单里：收着的时候名字变亮 -->
        <#list menus as group>
        <#assign groupCurrent = group.children?map(item -> item.code)?seq_contains(active)>
        <div class="menu-group" data-menu="${group.code}"<#if groupCurrent> data-current</#if>>
            <button type="button" class="menu-group-title" data-menu-toggle><@menuIcon code=group.code /><span>${group.name}</span><@menuArrow /></button>
            <div class="menu-children">
                <#list group.children as menu>
                <#if menu.code == "content">
                <@categoryMenus menu=menu active=active />
                <#else>
                <a class="menu-item<#if menu.code == active> active</#if>" href="${rc.contextPath}${menu.path}"><@menuIcon code=menu.code /><span>${menu.name}</span></a>
                </#if>
                </#list>
            </div>
        </div>
        <#else>
        <div class="menu-empty">当前账号没有可用的菜单</div>
        </#list>
    </nav>
    <script src="${rc.contextPath}/assets/admin/sidebar.js"></script>
</aside>
<header class="topbar">
    <#-- 现在管的是哪个站点，由地址栏里的域名决定。选别的站点就跳到那个站点的域名下的后台（adminSiteUrls 是各站点后台的地址）；
         还没填域名的站点没有地址，选不了 -->
    <div class="topbar-site">
        <label for="topbarSite">当前站点</label>
        <select id="topbarSite" onchange="if (this.value) { location.href = this.value; }">
            <#list adminSites as item>
            <#if item.id == currentSiteId>
            <option value="" selected>${item.name}<#if !item.enabled>（已停用）</#if></option>
            <#elseif adminSiteUrls[item.id?c]??>
            <option value="${adminSiteUrls[item.id?c]}">${item.name}<#if !item.enabled>（已停用）</#if></option>
            <#else>
            <option value="" disabled>${item.name}（暂无域名）</option>
            </#if>
            </#list>
        </select>
    </div>
    <div class="topbar-user">
        <#-- 点名字展开小菜单："修改密码"收在这里；"退出"单独一个按钮放在右边 -->
        <details class="user-menu">
            <summary class="user-summary">
                <span class="user-avatar"><@menuIcon code="user" /></span>
                <span class="user-name">${loginUser.nickname}（${loginUser.username}）</span>
                <svg class="user-caret" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>
            </summary>
            <div class="user-dropdown">
                <a href="${rc.contextPath}/admin/password">修改密码</a>
            </div>
        </details>
        <form method="post" action="${rc.contextPath}/admin/logout">
            <button type="submit" class="btn btn-logout">退出</button>
        </form>
    </div>
</header>
<main class="content">
    <#-- 有面包屑的页面用顶上那一条导航就够了，不再重复写一遍大标题；没有面包屑的页面（后台首页等）才显示标题 -->
    <#if crumbs?has_content>
    <div class="crumb-bar">
        <nav class="admin-crumb" aria-label="当前位置">
            <span class="admin-crumb-label">当前位置：</span>
            <#list crumbs as item>
            <#if item.url?has_content>
            <a href="${rc.contextPath}${item.url}">${item.name}</a>
            <#else>
            <span class="admin-crumb-current">${item.name}</span>
            </#if>
            <#if item_has_next><span class="admin-crumb-sep">/</span></#if>
            </#list>
        </nav>
    </div>
    <#else>
    <div class="page-head">
        <h1 class="page-title">${title}</h1>
    </div>
    </#if>
    <#if message??>
    <div class="alert alert-success">${message}</div>
    </#if>
    <#if error??>
    <div class="alert alert-error">${error}</div>
    </#if>
    <#nested>
</main>
</body>
</html>
</#macro>
