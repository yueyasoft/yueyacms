<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/category">
<#-- 翻页、开关、弹层保存以后都要带回来的条件：搜索词和每页条数 -->
<#assign listQuery = (keyword?has_content?then("keyword=" + keyword?url + "&", "")) + "size=" + page.pageSize?c>
<@layout.page title="栏目管理" active="category" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "栏目管理", "url": ""}]>
<#-- 搜索和新建：关键字按栏目名称、简介找 -->
<form class="cat-toolbar" method="get" action="${baseUrl}">
    <div class="cat-search">
        <input type="hidden" name="size" value="${page.pageSize?c}">
        <input type="text" name="keyword" value="${keyword}" maxlength="50" placeholder="搜索栏目名称、描述...">
        <button type="submit" title="搜索">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.8-3.8"/></svg>
        </button>
    </div>
    <#-- 点按钮在当前页弹层里填，不跳走；浏览器不支持弹层时照旧打开新增页 -->
    <div class="cat-toolbar-buttons">
        <#-- 栏目包里有模板，有模板管理权限才能导入导出 -->
        <#if canEditTemplate>
        <a class="btn btn-outline-primary" href="${baseUrl}/package/import">导入栏目</a>
        <a class="btn btn-outline-primary" href="${baseUrl}/package/export">导出栏目</a>
        </#if>
        <a class="btn btn-primary dialog-open" href="${baseUrl}/new" data-url="${baseUrl}/form?${listQuery}" data-title="新增栏目">＋ 新建栏目</a>
    </div>
</form>
<div class="cat-table-wrap">
    <table class="cat-table">
        <thead>
            <tr>
                <th>栏目名称</th>
                <th>类型</th>
                <th>网址</th>
                <th>排序</th>
                <th>是否显示</th>
                <th>操作</th>
            </tr>
        </thead>
        <tbody>
            <#list page.items as category>
            <tr>
                <td><#if category.child><span class="cat-child-mark">└</span></#if><b class="cat-name-title">${category.name}</b></td>
                <td><#if (category.typeCode!"") == "page">单页<#else>${typeNames[category.typeCode!""]!""}</#if></td>
                <td class="cat-url">/${category.path}/</td>
                <td class="cat-sort">${category.sort}</td>
                <td>
                    <#-- 点开关直接提交：勾着是显示，不勾是隐藏 -->
                    <form class="switch-form" method="post" action="${baseUrl}/${category.id}/visible">
                        <input type="hidden" name="keyword" value="${keyword}">
                        <input type="hidden" name="page" value="${page.page?c}">
                        <input type="hidden" name="size" value="${page.pageSize?c}">
                        <label class="switch" title="点一下切换显示或隐藏">
                            <input type="checkbox" name="visible" value="true"<#if category.visible> checked</#if>>
                            <span class="switch-track"></span>
                            <span class="switch-thumb"></span>
                        </label>
                    </form>
                </td>
                <td class="cat-actions">
                    <#-- 单页栏目不发内容：页面就是它的单页模板 -->
                    <#if singlePageIds?seq_contains(category.id)>
                    <#if canEditTemplate>
                    <a href="${baseUrl}/${category.id}/template/list">模板</a>
                    </#if>
                    <#else>
                    <a href="${rc.contextPath}/admin/content/${category.id}">内容管理</a>
                    <#if canEditTemplate>
                    <a href="${baseUrl}/${category.id}/template/list">列表模板</a>
                    <a href="${baseUrl}/${category.id}/template/detail">内容模板</a>
                    </#if>
                    </#if>
                    <a class="dialog-open" href="${baseUrl}/${category.id}/edit" data-url="${baseUrl}/form?id=${category.id}&${listQuery}" data-title="编辑栏目">编辑</a>
                    <form method="post" action="${baseUrl}/${category.id}/delete" onsubmit="return confirm('确定删除这个栏目吗？删除后不能恢复。');">
                        <button type="submit" class="link-button danger">删除</button>
                    </form>
                </td>
            </tr>
            <#else>
            <tr>
                <td class="table-empty" colspan="6">暂无栏目</td>
            </tr>
            </#list>
        </tbody>
    </table>
</div>
<div class="cat-pager">
    <span>共 ${page.total} 条</span>
    <form method="get" action="${baseUrl}">
        <input type="hidden" name="keyword" value="${keyword}">
        <select name="size" onchange="this.form.submit()">
            <#list [10, 20, 50] as option>
            <option value="${option}"<#if option == page.pageSize> selected</#if>>${option}条/页</option>
            </#list>
        </select>
    </form>
    <#if page.hasPrevious>
    <a class="pager-btn" href="${baseUrl}?${listQuery}&page=${(page.page - 1)?c}" title="上一页">‹</a>
    <#else>
    <span class="pager-btn disabled">‹</span>
    </#if>
    <span class="pager-current">${page.page}</span>
    <#if page.hasNext>
    <a class="pager-btn" href="${baseUrl}?${listQuery}&page=${(page.page + 1)?c}" title="下一页">›</a>
    <#else>
    <span class="pager-btn disabled">›</span>
    </#if>
    <form method="get" action="${baseUrl}">
        <input type="hidden" name="keyword" value="${keyword}">
        <input type="hidden" name="size" value="${page.pageSize?c}">
        <label class="pager-jump">前往 <input type="number" name="page" min="1" max="${page.totalPages}" value="${page.page?c}"> 页</label>
        <button type="submit" class="visually-hidden">跳转</button>
    </form>
</div>
<#-- 修改、新增栏目用的弹层：点"编辑""新建栏目"在当前页打开，保存后弹层关掉，列表原地刷新 -->
<dialog class="admin-dialog" id="categoryDialog">
    <div class="admin-dialog-head">
        <span class="admin-dialog-title" id="categoryDialogTitle"></span>
        <button type="button" class="admin-dialog-close" id="categoryDialogClose" title="关闭">×</button>
    </div>
    <div class="admin-dialog-body" id="categoryDialogBody"></div>
</dialog>
<script src="${rc.contextPath}/assets/admin/category-form.js"></script>
<script>
// 表格里的显示开关：点一下就把这一行的表单提交上去，改完页面会自动刷新回来
document.querySelectorAll('.switch input[type="checkbox"]').forEach(function (box) {
    box.addEventListener('change', function () {
        box.form.submit();
    });
});

// 修改、新增栏目：在弹层里打开。浏览器不支持弹层时，链接照旧打开整页
(function () {
    var dialog = document.getElementById('categoryDialog');
    var title = document.getElementById('categoryDialogTitle');
    var body = document.getElementById('categoryDialogBody');
    if (!dialog || !dialog.showModal) {
        return;
    }
    function bindSubmit() {
        var form = body.querySelector('form');
        if (!form) {
            return;
        }
        form.addEventListener('submit', function (e) {
            e.preventDefault();
            // 不跟着跳转：成功时程序回一个跳转，这里接住后关掉弹层、刷新列表（提示消息照样能显示出来）；
            // 填错了程序回的是带着错误的表单，放回弹层里接着改
            fetch(form.action, { method: 'POST', body: new FormData(form), headers: { 'X-Dialog': '1' }, redirect: 'manual' })
                .then(function (resp) {
                    if (resp.type === 'opaqueredirect' || resp.status === 0) {
                        dialog.close();
                        location.reload();
                        return null;
                    }
                    return resp.text();
                })
                .then(function (html) {
                    if (html === null) {
                        return;
                    }
                    body.innerHTML = html;
                    window.cmsCategoryForm(body);
                    bindSubmit();
                });
        });
    }
    document.querySelectorAll('.dialog-open').forEach(function (link) {
        link.addEventListener('click', function (e) {
            e.preventDefault();
            title.textContent = link.getAttribute('data-title') || '';
            body.innerHTML = '<p class="admin-dialog-loading">正在打开…</p>';
            dialog.showModal();
            fetch(link.getAttribute('data-url'))
                .then(function (resp) { return resp.text(); })
                .then(function (html) {
                    body.innerHTML = html;
                    window.cmsCategoryForm(body);
                    bindSubmit();
                });
        });
    });
    document.getElementById('categoryDialogClose').addEventListener('click', function () {
        dialog.close();
    });
    dialog.addEventListener('click', function (e) {
        // 点弹层外面的灰底也关掉
        if (e.target === dialog) {
            dialog.close();
        }
    });
})();
</script>
</@layout.page>
