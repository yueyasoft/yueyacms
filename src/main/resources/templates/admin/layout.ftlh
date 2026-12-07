<#-- 后台通用外框：顶部栏 + 左侧菜单 + 内容区。各页面用 <@layout.page> 包住自己的内容。
     subtitle 是标题下面那行小字说明，没写就不显示 -->
<#-- 菜单前面那个小图标（Layui 图标），按菜单代号给；新加的菜单在这里加一行，没加的给一个圆圈 -->
<#assign menuIcons = {
    "group-content": "layui-icon-file-b",
    "group-site": "layui-icon-component",
    "group-stat": "layui-icon-chart",
    "group-system": "layui-icon-set",
    "stat": "layui-icon-chart-screen",
    "stat-source": "layui-icon-share",
    "stat-page": "layui-icon-read",
    "stat-region": "layui-icon-location",
    "stat-spider": "layui-icon-engine",
    "stat-log": "layui-icon-list",
    "category": "layui-icon-app",
    "template": "layui-icon-template",
    "content": "layui-icon-file",
    "tag": "layui-icon-note",
    "link": "layui-icon-link",
    "generate": "layui-icon-release",
    "file": "layui-icon-picture",
    "site": "layui-icon-website",
    "user": "layui-icon-user",
    "role": "layui-icon-group",
    "log": "layui-icon-log"
}>
<#macro menuIcon code>
<i class="layui-icon ${menuIcons[code]!"layui-icon-circle"} menu-icon" aria-hidden="true"></i>
</#macro>
<#-- 能展开的菜单右边的箭头：展开时朝下，收起时朝左（朝左靠样式转过去） -->
<#macro menuArrow>
<i class="layui-icon layui-icon-down menu-arrow" aria-hidden="true"></i>
</#macro>
<#-- 左侧"内容管理"下面列的是当前站点能发内容的栏目，点栏目看它的内容。单页栏目不发内容，不列出来。
     正在看的栏目（内容列表、写文章页面上的 category）显示成选中的样子 -->
<#macro categoryMenus menu active>
<#list menuCategories![] as item>
<a class="menu-leaf<#if menu.code == active && category?? && category.id == item.id> active</#if>" href="${rc.contextPath}/admin/content/${item.id}" title="${item.name}"><#if item.child>└ </#if>${item.name}</a>
<#else>
<a class="menu-leaf" href="${rc.contextPath}${menu.path}">暂无栏目</a>
</#list>
<#-- 所有栏目的内容放在一页搜、筛（contentSearch 为真表示现在就在这一页） -->
<a class="menu-leaf<#if menu.code == active && (contentSearch!false)> active</#if>" href="${rc.contextPath}/admin/content/search">全站内容</a>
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
<#-- 界面组件用 Layui（按钮、输入框、表格、弹层）。layui-theme.css 把它的绿色主色换成外框的蓝色 -->
<link rel="stylesheet" href="${rc.contextPath}/assets/layui/css/layui.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/admin.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/shell.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/layui-theme.css">
<#if stylesheet?has_content>
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/${stylesheet}">
</#if>
<#-- 放在头部：各页面自己的脚本要直接用 layui -->
<script src="${rc.contextPath}/assets/layui/layui.js"></script>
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
         还没填域名的站点没有地址，选不了。下拉框由 Layui 渲染，能输字搜站点；选了以后跳转写在 admin.js -->
    <div class="topbar-site layui-form">
        <span>当前站点</span>
        <select id="topbarSite" lay-filter="topbarSite" lay-search>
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
        <#-- 点名字弹出 Layui 下拉菜单："修改密码"收在这里（菜单由 admin.js 接上）；"退出"单独一个按钮放在右边 -->
        <button type="button" class="user-summary" id="userMenu" data-password-url="${rc.contextPath}/admin/password">
            <span class="user-avatar"><@menuIcon code="user" /></span>
            <span class="user-name">${loginUser.nickname}（${loginUser.username}）</span>
            <i class="layui-icon layui-icon-down user-caret" aria-hidden="true"></i>
        </button>
        <form method="post" action="${rc.contextPath}/admin/logout">
            <button type="submit" class="layui-btn layui-btn-primary"><i class="layui-icon layui-icon-logout"></i> 退出</button>
        </form>
    </div>
</header>
<main class="content">
    <#-- 有面包屑的页面用顶上那一条导航就够了，不再重复写一遍大标题；没有面包屑的页面（后台首页等）才显示标题 -->
    <#if crumbs?has_content>
    <#-- Layui 面包屑：中间的分隔线由 Layui 加上，最后一级是当前页，不能点 -->
    <div class="crumb-bar">
        <span class="admin-crumb-label">当前位置：</span>
        <span class="layui-breadcrumb">
            <#list crumbs as item>
            <#if item.url?has_content>
            <a href="${rc.contextPath}${item.url}">${item.name}</a>
            <#else>
            <a><cite>${item.name}</cite></a>
            </#if>
            </#list>
        </span>
    </div>
    <#else>
    <div class="page-head">
        <h1 class="page-title">${title}</h1>
    </div>
    </#if>
    <#-- 操作结果由 admin.js 用弹层显示（成功的一闪而过，出错的要点确定）；脚本没跑起来时这两条照样显示在页面上 -->
    <#if message??>
    <div class="alert alert-success" data-flash="success">${message}</div>
    </#if>
    <#if error??>
    <div class="alert alert-error" data-flash="error">${error}</div>
    </#if>
    <#nested>
</main>
<script src="${rc.contextPath}/assets/admin/admin.js"></script>
</body>
</html>
</#macro>
