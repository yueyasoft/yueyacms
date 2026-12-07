<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>

<#-- 做完操作要回到原来那一页、原来的搜索条件，所以每个操作的表单里都带着它们 -->
<#macro keepPlace>
    <input type="hidden" name="page" value="${page.page}">
    <#if filter.keyword??><input type="hidden" name="keyword" value="${filter.keyword}"></#if>
    <#if filter.status??><input type="hidden" name="status" value="${filter.status}"></#if>
    <#if filter.mark??><input type="hidden" name="mark" value="${filter.mark}"></#if>
</#macro>

<#-- 列表里的一个操作按钮：点了以后提交到 baseUrl/内容编号/path，做完回到当前页 -->
<#macro action item path label danger=false confirmText="">
<form method="post" action="${baseUrl}/${item.id}/${path}"<#if confirmText?has_content> onsubmit="return confirm('${confirmText}');"</#if>>
    <@keepPlace />
    <button type="submit" class="link-button<#if danger> danger</#if>">${label}</button>
</form>
</#macro>

<#-- 筛选状态的下拉框里的一项 -->
<#macro statusOption value label>
<option value="${value}"<#if filter.status?? && filter.status == value> selected</#if>>${label}</option>
</#macro>

<#-- 面包屑最后一级是正在看的栏目；一个能发内容的栏目都没有时只到"内容管理" -->
<#assign crumbs = [{"name": "后台首页", "url": "/admin"}]>
<#if category??>
<#assign crumbs = crumbs + [{"name": "内容管理", "url": "/admin/content"}, {"name": category.name, "url": ""}]>
<#else>
<#assign crumbs = crumbs + [{"name": "内容管理", "url": ""}]>
</#if>
<@layout.page title=category???then(category.name, "内容管理") active="content" crumbs=crumbs>
<#if categories?size == 0>
<div class="panel panel-empty">暂无栏目</div>
<#else>
<#-- 每个栏目的内容在它自己的表里，所以先在左侧菜单"内容管理"下面选栏目，再看这个栏目的内容 -->
<#if !category??>
<div class="panel panel-empty">暂无内容</div>
<#else>
<#assign baseUrl = rc.contextPath + "/admin/content/" + category.id>
<div class="toolbar">
    <form class="toolbar-search" method="get" action="${baseUrl}">
        <input class="form-input" name="keyword" type="text" value="${filter.keyword!}" maxlength="50" placeholder="标题或副标题里的字">
        <select class="form-select" name="status">
            <option value="">全部状态</option>
            <@statusOption value=0 label="草稿" />
            <@statusOption value=1 label="已发布" />
            <@statusOption value=2 label="已下线" />
            <@statusOption value=3 label="待审核" />
            <@statusOption value=4 label="在回收站" />
        </select>
        <select class="form-select" name="mark">
            <option value="">不限</option>
            <#list marks as item>
            <option value="${item.code}"<#if filter.mark?? && filter.mark == item.code> selected</#if>>只看${item.label}的</option>
            </#list>
        </select>
        <button type="submit" class="btn">搜索</button>
        <#if !filter.empty>
        <a href="${baseUrl}">清除条件</a>
        </#if>
    </form>
    <a class="btn btn-primary" href="${baseUrl}/new">新增${category.name}</a>
</div>
<#-- 批量操作的表单。勾选框在下面的表格里，用 form="batchForm" 归到这个表单：表格每一行里还有自己的小表单，表单不能套表单 -->
<form class="batch-bar" id="batchForm" method="post" action="${baseUrl}/batch">
    <@keepPlace />
    <span>把勾选的：</span>
    <#list batchActions as item>
    <button type="submit" name="action" value="${item.code}" class="btn btn-small<#if item.danger> btn-danger</#if>"<#if item.confirmText??> data-confirm="${item.confirmText}"</#if>>${item.labelFor(needReview)}</button>
    </#list>
    <#-- 移动到别的栏目：点按钮弹窗选目标栏目 -->
    <#if moveTargets?has_content>
    <button type="button" class="btn btn-small" id="openMoveDialog">移动到</button>
    </#if>
</form>
<#-- 移动到栏目的弹窗 -->
<#if moveTargets?has_content>
<dialog class="admin-dialog" id="moveDialog">
    <div class="admin-dialog-head">
        <span class="admin-dialog-title">移动到栏目</span>
        <button type="button" class="admin-dialog-close" id="closeMoveDialog" title="关闭">×</button>
    </div>
    <div class="admin-dialog-body">
        <form id="moveForm" method="post" action="${baseUrl}/batch">
            <@keepPlace />
            <input type="hidden" name="action" value="move">
            <div class="form-row">
                <label class="form-label">选择目标栏目</label>
                <#list moveTargets as target>
                <label class="move-target-option">
                    <input type="radio" name="moveTo" value="${target.id}" required>
                    ${target.name}
                </label>
                </#list>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">确定移动</button>
                <button type="button" class="btn" id="cancelMove">取消</button>
            </div>
        </form>
    </div>
</dialog>
</#if>
<table class="table">
    <thead>
        <tr>
            <th class="table-check"><input type="checkbox" data-role="check-all" title="本页全选"></th>
            <th>编号</th>
            <th>缩略图</th>
            <th>标题</th>
            <th>作者</th>
            <th>状态</th>
            <th>排序</th>
            <th>浏览量</th>
            <th>发布时间</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as item>
        <tr>
            <td class="table-check"><input type="checkbox" name="ids" value="${item.id}" form="batchForm"></td>
            <td>${item.id}</td>
            <td><#if item.cover??><img class="table-thumb" src="${rc.contextPath}${item.cover}" alt=""></#if></td>
            <td><#if item.top><span class="tag tag-primary">置顶</span> </#if><#if item.headline><span class="tag tag-primary">头条</span> </#if><#if item.recommend><span class="tag tag-primary">推荐</span> </#if>${item.title}</td>
            <td>${item.author!}</td>
            <td><span class="tag<#if item.published> tag-success<#elseif item.pending> tag-warning</#if>">${item.statusText}</span></td>
            <td>${item.sort}</td>
            <td>${item.views}</td>
            <td>${item.publishAtText}</td>
            <td class="table-actions">
                <#-- 回收站里的只能预览、恢复、彻底删除 -->
                <#if item.deleted>
                <a href="${baseUrl}/${item.id}/preview" target="_blank">预览</a>
                <@action item=item path="restore" label="恢复" />
                <@action item=item path="purge" label="彻底删除" danger=true confirmText="确定彻底删除这条内容吗？彻底删除后不能恢复。" />
                <#else>
                <a href="${baseUrl}/${item.id}/edit">修改</a>
                <a href="${baseUrl}/${item.id}/preview" target="_blank">预览</a>
                <#-- 待审核的：不用审核的人能通过、退回；要审核的人已经提交过了，不再显示发布 -->
                <#if item.published>
                <@action item=item path="offline" label="下线" />
                <#elseif item.pending>
                <#if !needReview>
                <@action item=item path="approve" label="通过" />
                <@action item=item path="reject" label="退回" />
                </#if>
                <#else>
                <@action item=item path="publish" label=needReview?then("提交审核", "发布") />
                </#if>
                <#if item.top>
                <@action item=item path="top?top=false" label="取消置顶" />
                <#else>
                <@action item=item path="top?top=true" label="置顶" />
                </#if>
                <@action item=item path="delete" label="删除" danger=true confirmText="确定把这条内容放进回收站吗？在状态里选「在回收站」可以找回来。" />
                </#if>
            </td>
        </tr>
        <#else>
        <tr>
            <td class="table-empty" colspan="10">暂无内容</td>
        </tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl query=filter.query />
<script src="${rc.contextPath}/assets/admin/content-list.js"></script>
<#if moveTargets?has_content>
<script>
// 移动到栏目的弹窗
(function () {
    var dialog = document.getElementById('moveDialog');
    var form = document.getElementById('moveForm');
    var openBtn = document.getElementById('openMoveDialog');
    var closeBtn = document.getElementById('closeMoveDialog');
    var cancelBtn = document.getElementById('cancelMove');
    var batchForm = document.getElementById('batchForm');

    if (!dialog || !dialog.showModal) {
        // 浏览器不支持弹窗，改成普通提交
        openBtn.type = 'submit';
        openBtn.setAttribute('form', 'batchForm');
        openBtn.name = 'action';
        openBtn.value = 'move';
        openBtn.onclick = function() {
            var checked = batchForm.querySelectorAll('input[name="ids"]:checked');
            if (checked.length === 0) {
                alert('请先勾选内容');
                return false;
            }
            var target = prompt('请输入目标栏目编号');
            if (!target) return false;
            var input = document.createElement('input');
            input.type = 'hidden';
            input.name = 'moveTo';
            input.value = target;
            batchForm.appendChild(input);
        };
        return;
    }

    // 点"移动到"打开弹窗
    openBtn.addEventListener('click', function () {
        var checked = document.querySelectorAll('input[name="ids"]:checked');
        if (checked.length === 0) {
            alert('请先勾选内容');
            return;
        }
        // 把勾选的 id 复制到移动表单里
        var oldIds = form.querySelectorAll('input[name="ids"]');
        oldIds.forEach(function(input) { input.remove(); });
        checked.forEach(function (box) {
            var input = document.createElement('input');
            input.type = 'hidden';
            input.name = 'ids';
            input.value = box.value;
            form.appendChild(input);
        });
        dialog.showModal();
    });

    // 点关闭按钮关掉弹窗
    closeBtn.addEventListener('click', function () {
        dialog.close();
    });

    // 点取消关掉弹窗
    cancelBtn.addEventListener('click', function () {
        dialog.close();
    });

    // 点弹窗外面的灰底也关掉
    dialog.addEventListener('click', function (e) {
        if (e.target === dialog) {
            dialog.close();
        }
    });

    // 提交前确认
    form.addEventListener('submit', function (e) {
        var checked = form.querySelectorAll('input[name="ids"]');
        var selected = form.querySelector('input[name="moveTo"]:checked');
        if (!selected) {
            alert('请选择目标栏目');
            e.preventDefault();
            return;
        }
        var targetName = selected.parentElement.textContent.trim();
        if (!confirm('确定把勾选的 ' + checked.length + ' 条内容移动到「' + targetName + '」吗？')) {
            e.preventDefault();
        }
    });
})();
</script>
</#if>
</#if>
</#if>
</@layout.page>
