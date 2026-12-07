<#-- 后台内容的搜索条：搜索词、栏目、状态、记号，提交到「全站内容」页（ContentSearchController）。
     栏目内容列表和全站内容页都用它。filter 是现在的条件，categories 是能选的栏目，chosenCategoryId 是选着的栏目（没有就是全站） -->
<#macro bar filter marks categories chosenCategoryId="">
<form class="toolbar-search layui-form" method="get" action="${rc.contextPath}/admin/content/search">
    <div class="layui-input-wrap">
        <div class="layui-input-prefix"><i class="layui-icon layui-icon-search"></i></div>
        <input class="layui-input" name="keyword" type="text" value="${filter.keyword!}" maxlength="50" placeholder="标题或副标题里的字">
    </div>
    <select class="layui-select" name="categoryId" lay-search>
        <option value="">全部栏目</option>
        <#list categories as item>
        <option value="${item.id?c}"<#if chosenCategoryId?has_content && chosenCategoryId?c == item.id?c> selected</#if>><#if item.child>└ </#if>${item.name}</option>
        </#list>
    </select>
    <select class="layui-select" name="status">
        <option value="">全部状态</option>
        <#list [[0, "草稿"], [1, "已发布"], [2, "已下线"], [3, "待审核"], [4, "在回收站"]] as option>
        <option value="${option[0]}"<#if filter.status?? && filter.status == option[0]> selected</#if>>${option[1]}</option>
        </#list>
    </select>
    <select class="layui-select" name="mark">
        <option value="">不限</option>
        <#list marks as item>
        <option value="${item.code}"<#if filter.mark?? && filter.mark == item.code> selected</#if>>只看${item.label}的</option>
        </#list>
    </select>
    <button type="submit" class="layui-btn layui-btn-primary"><i class="layui-icon layui-icon-search"></i> 搜索</button>
</form>
</#macro>
