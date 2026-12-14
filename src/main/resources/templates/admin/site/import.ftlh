<#import "/admin/layout.ftlh" as layout>
<#assign baseUrl = rc.contextPath + "/admin/site/" + site.id?c + "/package">
<#-- 整站导入的确认页：包在站点列表上点「导入」传上来，这里列出包和站点的差异，只导勾上的 -->
<@layout.page title="导入整站数据" active="site" stylesheet="category.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "站点管理", "url": "/admin/site"}, {"name": "导入整站数据", "url": ""}]>
<#macro badge action>
<#switch action.name()>
<#case "NEW"><span class="layui-badge layui-bg-green">新的</span><#break>
<#case "DIFFERENT"><span class="layui-badge layui-bg-orange">不一样</span><#break>
<#case "SAME"><span class="layui-badge-rim">一样</span><#break>
<#case "SITE_ONLY"><span class="layui-badge-rim">包里没有，保留</span><#break>
<#default><span class="layui-badge layui-bg-orange">类型或上级栏目不同，不导入</span>
</#switch>
</#macro>
<#macro pick name value action>
<#if action.selectable()><input type="checkbox" name="${name}" value="${value}" title="导入" checked></#if>
</#macro>
<#macro fileTable title name rows>
<#if rows?has_content>
<h2 class="pack-title">${title}</h2>
<div class="cat-table-wrap">
    <table class="cat-table">
        <thead>
            <tr>
                <th>文件</th>
                <th>比对</th>
                <th>导入</th>
            </tr>
        </thead>
        <tbody>
            <#list rows as row>
            <tr>
                <td><b class="cat-name-title">${row.file()}</b></td>
                <td><@badge action=row.action() /></td>
                <td><@pick name=name value=row.file() action=row.action() /></td>
            </tr>
            </#list>
        </tbody>
    </table>
</div>
</#if>
</#macro>
<form class="layui-form" method="post" action="${baseUrl}/import/confirm">
    <#if plan.settings()?has_content>
    <h2 class="pack-title">站点设置</h2>
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th>项目</th>
                    <th>站点里</th>
                    <th>包里</th>
                    <th>比对</th>
                    <th>导入</th>
                </tr>
            </thead>
            <tbody>
                <#list plan.settings() as row>
                <tr>
                    <td><b class="cat-name-title">${row.label()}</b></td>
                    <td>${row.siteValue()!""}</td>
                    <td>${row.packageValue()!""}</td>
                    <td><@badge action=row.action() /></td>
                    <td><@pick name="settings" value=row.key() action=row.action() /></td>
                </tr>
                </#list>
            </tbody>
        </table>
    </div>
    </#if>

    <h2 class="pack-title">栏目</h2>
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th>栏目名称</th>
                    <th>英文代号</th>
                    <th>类型</th>
                    <th>用的模板</th>
                    <th>比对</th>
                    <th>导入</th>
                </tr>
            </thead>
            <tbody>
                <#list plan.categories() as row>
                <tr>
                    <td><b class="cat-name-title">${row.name()}</b><#if row.siteName()?? && row.siteName() != row.name()> <span class="pack-files">（站点里是「${row.siteName()}」）</span></#if></td>
                    <td class="cat-url"><#if row.parentCode()??>${row.parentCode()}/</#if>${row.code()}</td>
                    <td>${row.typeName()}</td>
                    <td class="pack-files">${row.templates()}</td>
                    <td><@badge action=row.action() /></td>
                    <td><@pick name="categories" value=row.code() action=row.action() /></td>
                </tr>
                <#else>
                <tr>
                    <td class="table-empty" colspan="6">没有栏目</td>
                </tr>
                </#list>
            </tbody>
        </table>
    </div>

    <#if plan.contents()?has_content || plan.links()??>
    <h2 class="pack-title">内容</h2>
    <div class="cat-table-wrap">
        <table class="cat-table">
            <thead>
                <tr>
                    <th>栏目</th>
                    <th>站点里</th>
                    <th>包里</th>
                    <th>替换</th>
                </tr>
            </thead>
            <tbody>
                <#list plan.contents() as row>
                <tr>
                    <td><b class="cat-name-title">${row.name()}</b></td>
                    <td>${row.siteCount()} 条</td>
                    <td>${row.packageCount()} 条</td>
                    <td><input type="checkbox" name="contents" value="${row.code()}" title="替换"<#if row.checkedByDefault()> checked</#if>></td>
                </tr>
                </#list>
                <#if plan.links()??>
                <tr>
                    <td><b class="cat-name-title">友情链接</b></td>
                    <td>${plan.links().siteCount()} 条</td>
                    <td>${plan.links().packageCount()} 条</td>
                    <td><input type="checkbox" name="links" value="true" title="替换"<#if plan.links().checkedByDefault()> checked</#if>></td>
                </tr>
                </#if>
            </tbody>
        </table>
    </div>
    </#if>

    <@fileTable title="模板" name="templates" rows=plan.templates() />
    <@fileTable title="样式文件" name="themeFiles" rows=plan.themeFiles() />
    <@fileTable title="上传的文件" name="uploads" rows=plan.uploads() />

    <div class="form-actions">
        <button type="submit" class="layui-btn">导入勾选的</button>
        <button type="submit" class="layui-btn layui-btn-danger" formaction="${baseUrl}/import/replace" formnovalidate
            data-confirm="确定清空 ${site.domain} 的全部数据，再整站导入吗？">清空站点后整站导入</button>
        <button type="submit" class="layui-btn layui-btn-primary" formaction="${baseUrl}/import/cancel" formnovalidate>取消</button>
    </div>
</form>
</@layout.page>
