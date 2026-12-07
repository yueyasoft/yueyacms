<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/category/package">
<#-- 导入栏目分两步：先传包，再看清单确认。plan 有值时是第二步 -->
<@layout.page title="导入栏目" active="category" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "栏目管理", "url": "/admin/category"}, {"name": "导入栏目", "url": ""}]>
<#if !plan??>
<form class="pack-upload" method="post" action="${baseUrl}/import/upload" enctype="multipart/form-data">
    <input class="layui-input" type="file" name="file" accept=".zip" required>
    <div class="form-actions">
        <button type="submit" class="layui-btn"><i class="layui-icon layui-icon-upload"></i> 上传，看看会怎么导入</button>
        <a class="layui-btn layui-btn-primary" href="${rc.contextPath}/admin/category"><i class="layui-icon layui-icon-left"></i> 返回</a>
    </div>
</form>
<#else>
<form class="layui-form" method="post" action="${baseUrl}/import/confirm">
    <h2 class="pack-title">栏目</h2>
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th>栏目名称</th>
                    <th>英文代号</th>
                    <th>类型</th>
                    <th>用的模板</th>
                    <th>怎么处理</th>
                </tr>
            </thead>
            <tbody>
                <#list plan.categories() as row>
                <tr>
                    <td><b class="cat-name-title">${row.name()}</b></td>
                    <td class="cat-url"><#if row.parentCode()??>${row.parentCode()}/</#if>${row.code()}</td>
                    <td>${row.typeName()}</td>
                    <td class="pack-files">${row.templates()}</td>
                    <td>
                        <#if row.action().name() == "CREATE">
                        <span class="layui-badge layui-bg-green">新建</span>
                        <#elseif row.action().name() == "EXISTS">
                        <span class="layui-badge layui-bg-orange">已有「${row.existingName()}」</span>
                        <span class="pack-overwrite"><input type="checkbox" name="overwriteCodes" value="${row.code()}" title="覆盖栏目设置"></span>
                        <#else>
                        <span class="layui-badge layui-bg-orange">已有同代号的栏目，类型或上级栏目不同，不导入</span>
                        </#if>
                    </td>
                </tr>
                </#list>
            </tbody>
        </table>
    </div>

    <h2 class="pack-title">模板和样式文件</h2>
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th>文件</th>
                    <th>种类</th>
                    <th>怎么处理</th>
                </tr>
            </thead>
            <tbody>
                <#list plan.files() as row>
                <tr>
                    <td><b class="cat-name-title">${row.file()}</b></td>
                    <td>${row.kindLabel()}</td>
                    <td>
                        <#if row.action().name() == "NEW">
                        <span class="layui-badge layui-bg-green">新的，放进去</span>
                        <#elseif row.action().name() == "SAME">
                        <span class="layui-badge-rim">站点里有，一模一样，直接用</span>
                        <#elseif row.action().name() == "UNUSED">
                        <span class="layui-badge-rim">用它的栏目不导入，不放</span>
                        <#else>
                        <span class="layui-badge layui-bg-orange">站点里有，内容不一样</span>
                        <span class="pack-overwrite"><input type="checkbox" name="overwriteFiles" value="${row.file()}" title="用包里的覆盖"></span>
                        <#if row.usedBy()?has_content><span class="pack-used">（这些栏目在用，覆盖后跟着变：${row.usedBy()}）</span></#if>
                        </#if>
                    </td>
                </tr>
                <#else>
                <tr>
                    <td class="table-empty" colspan="3">包里没有文件</td>
                </tr>
                </#list>
            </tbody>
        </table>
    </div>

    <div class="form-actions">
        <button type="submit" class="layui-btn">确认导入</button>
        <button type="submit" class="layui-btn layui-btn-primary" formaction="${baseUrl}/import/cancel" formnovalidate>不导了</button>
    </div>
</form>
</#if>
</@layout.page>
