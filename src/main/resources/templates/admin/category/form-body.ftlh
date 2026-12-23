<#-- 栏目的表单内容：新增和修改都用这一段。整页打开时由 form.ftlh 套上外框；
     在栏目列表的弹层里打开时，程序单独返回这一段，只换弹层里的内容。
     fragment 为真表示现在是在弹层里显示，错误提示和"返回"按这时候的样子排 -->
<#assign editing = category.id??>
<#-- 表单由 Layui 渲染（下拉框、勾选框、折叠面板），选栏目类型以后的联动见 category-form.js -->
<form class="form layui-form" method="post" action="${rc.contextPath}/admin/category/save">
    <#if (fragment!false) && error??>
    <div class="alert alert-error">${error}</div>
    </#if>
    <#if editing>
    <input type="hidden" name="id" value="${category.id}">
    </#if>
    <#-- 保存后回到列表时，把搜索条件和每页条数带回去 -->
    <input type="hidden" name="keyword" value="${keyword!}">
    <input type="hidden" name="page" value="${page!1}">
    <input type="hidden" name="size" value="${size!10}">
    <div class="form-row">
        <label class="form-label" for="name">栏目名称</label>
        <input class="layui-input" id="name" name="name" type="text" value="${category.name!}" maxlength="100" required>
    </div>
    <#if !editing>
    <div class="form-row">
        <label class="form-label" for="parentId">上级栏目</label>
        <select class="layui-select" id="parentId" name="parentId" lay-search>
            <option value="0">没有（这是一个大栏目）</option>
            <#list parentOptions![] as parent>
            <option value="${parent.id?c}"<#if category.parentId == parent.id> selected</#if>>${parent.name}（/${parent.code}/）</option>
            </#list>
        </select>
    </div>
    <div class="form-row">
        <label class="form-label" for="typeCode">栏目类型</label>
        <select class="layui-select" id="typeCode" name="typeCode" lay-filter="categoryType" required>
            <#list types as type>
            <option value="${type.code}"<#if type.code == chosenType> selected</#if><#if (singleTypeCodes![])?seq_contains(type.code)> data-single="1"</#if><#if type.code == specialTypeCode> data-special="1"</#if>>${type.name}</option>
            </#list>
        </select>
    </div>
    <#else>
    <#if parentName??>
    <div class="form-row">
        <label class="form-label">上级栏目</label>
        <div>${parentName}</div>
    </div>
    </#if>
    <#if typeName??>
    <div class="form-row">
        <label class="form-label">栏目类型</label>
        <div>${typeName}</div>
    </div>
    </#if>
    </#if>
    <#-- 专题栏目才有：调用哪个栏目的内容。新建时随选的栏目类型显示或收起（见 category-form.js） -->
    <#if !editing || (special!false)>
    <div class="form-row" data-role="source-row">
        <label class="form-label" for="sourceCategoryId">调用栏目</label>
        <select class="layui-select" id="sourceCategoryId" name="sourceCategoryId" lay-search>
            <option value="0">请选择</option>
            <#list sourceOptions![] as source>
            <option value="${source.id?c}"<#if category.sourceCategoryId == source.id> selected</#if>>${source.name}（/${source.path}/）</option>
            </#list>
        </select>
    </div>
    </#if>
    <div class="form-row">
        <label class="form-label" for="code">网址名称</label>
        <input class="layui-input" id="code" name="code" type="text" value="${category.code!}" maxlength="50" required>
    </div>
    <div class="form-row">
        <label class="form-label" for="sort">排序</label>
        <input class="layui-input" id="sort" name="sort" type="number" value="${category.sort}" required>
    </div>
    <div class="form-row">
        <label class="form-label" for="pageSize">每页显示几条</label>
        <input class="layui-input" id="pageSize" name="pageSize" type="number" value="${category.pageSize}" min="1" max="100" required>
    </div>
    <div class="form-row">
        <input type="checkbox" name="visible" value="true" title="导航显示"<#if category.visible> checked</#if>>
    </div>
    <#-- 选模板：只有能管模板的人看得到。新建时类型还能换，三种模板全放进来，由 category-form.js 按选的类型挑出能用的；
         修改时类型定了，这里直接只放能用的。"单独建一套"就是用网址名称起名建这个栏目自己的模板 -->
    <#if canPickTemplate!false>
    <#assign singlePage = editing && singleTypeCodes?seq_contains(category.typeCode!"")>
    <div class="form-row">
        <label class="form-label" for="listTemplate" data-role="list-template-label">${singlePage?then("单页模板", "列表模板")}</label>
        <select class="layui-select" id="listTemplate" name="listTemplate" lay-search>
            <option value="">单独建一套</option>
            <#if !editing || !singlePage>
            <#list listOptions as template>
            <option value="${template.file()}" data-kind="list"<#if (category.listTemplate!"") == template.file()> selected</#if>>${template.file()}</option>
            </#list>
            </#if>
            <#if !editing || singlePage>
            <#list pageOptions as template>
            <option value="${template.file()}" data-kind="page"<#if (category.listTemplate!"") == template.file()> selected</#if>>${template.file()}</option>
            </#list>
            </#if>
        </select>
    </div>
    <#if !singlePage>
    <div class="form-row">
        <label class="form-label" for="detailTemplate">内容模板</label>
        <select class="layui-select" id="detailTemplate" name="detailTemplate" lay-search>
            <option value="">单独建一套</option>
            <#list detailOptions as template>
            <#if !editing || template.typeCode() == (category.typeCode!"")>
            <option value="${template.file()}" data-type="${template.typeCode()}"<#if (category.detailTemplate!"") == template.file()> selected</#if>>${template.file()}</option>
            </#if>
            </#list>
        </select>
    </div>
    </#if>
    </#if>
    <div class="layui-collapse form-collapse">
    <div class="layui-colla-item">
    <div class="layui-colla-title">搜索引擎设置</div>
    <div class="layui-colla-content<#if category.title?? || category.keywords?? || category.description??> layui-show</#if>">
        <div class="form-row">
            <label class="form-label" for="title">网页标题</label>
            <input class="layui-input" id="title" name="title" type="text" value="${category.title!}" maxlength="200">
        </div>
        <div class="form-row">
            <label class="form-label" for="keywords">关键词</label>
            <input class="layui-input" id="keywords" name="keywords" type="text" value="${category.keywords!}" maxlength="300">
        </div>
        <div class="form-row">
            <label class="form-label" for="description">描述</label>
            <textarea class="layui-textarea" id="description" name="description" maxlength="500">${category.description!}</textarea>
        </div>
    </div>
    </div>
    </div>
    <div class="form-actions">
        <button type="submit" class="layui-btn">保存</button>
        <#if !(fragment!false)>
        <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/category"><i class="layui-icon layui-icon-left"></i> 返回</a>
        </#if>
    </div>
</form>
