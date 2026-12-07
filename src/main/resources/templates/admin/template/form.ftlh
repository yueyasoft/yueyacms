<#import "/admin/layout.ftlh" as layout>
<#-- 在线改一个模板文件或者站点的样式。栏目模板、站点的公用模板和样式都用这一页，从栏目管理或者模板管理进来。
     改的是哪个文件由程序定好（fileName），这里只能改内容。
     编辑框是 Ace 代码编辑器（见 code-editor.js）：行号、语法着色、搜索替换、Ctrl+S 保存。
     真正随表单提交的是下面那个文本框，编辑器里的内容随时写回它；编辑器没加载出来时，文本框照样能改 -->
<#-- 面包屑：后台首页 / 栏目管理或模板管理 / 模板名。页面标题是"栏目名：模板名"这种格式，最后一级只取冒号后面那段 -->
<#assign crumbs = [{"name": "后台首页", "url": "/admin"}, (activeMenu == "template")?then({"name": "模板管理", "url": "/admin/template"}, {"name": "栏目管理", "url": "/admin/category"})]>
<#assign lastCrumb = pageTitle?contains("：")?then(pageTitle?split("：")[1], pageTitle)>
<#assign crumbs = crumbs + [{"name": lastCrumb, "url": ""}]>
<@layout.page title=pageTitle active=activeMenu crumbs=crumbs>
<div class="layui-card">
    <div class="layui-card-header">
        ${pageTitle}
        <span class="code-file"><i class="layui-icon layui-icon-file"></i> ${fileName}</span>
    </div>
    <div class="layui-card-body">
    <form method="post" action="${rc.contextPath}${saveUrl}">
        <#-- 文本框开头的那个换行是故意留的：浏览器会吃掉开头的第一个换行，留一个给它吃，文件自己开头的换行才不会丢 -->
        <textarea class="layui-textarea code-editor" name="content" spellcheck="false" data-code-editor data-file="${fileName}">
${fileContent}</textarea>
        <div class="form-actions">
            <button type="submit" class="layui-btn">保存</button>
            <a class="layui-btn layui-btn-primary" href="${rc.contextPath}${backUrl}"><i class="layui-icon layui-icon-left"></i> 返回</a>
        </div>
    </form>
    </div>
</div>
<script src="${rc.contextPath}/assets/ace/ace.js"></script>
<script src="${rc.contextPath}/assets/admin/code-editor.js" data-ace-path="${rc.contextPath}/assets/ace"></script>
</@layout.page>
