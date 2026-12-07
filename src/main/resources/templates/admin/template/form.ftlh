<#import "/admin/layout.ftlh" as layout>
<#-- 在线改一个模板文件或者站点的样式。栏目模板、站点的公用模板和样式都用这一页，从栏目管理或者模板管理进来。
     改的是哪个文件由程序定好（fileName），这里只能改内容；fileHint 是这个文件在哪里的说明，fileNote 是哪些栏目在用（可以没有） -->
<#-- 面包屑：后台首页 / 栏目管理或模板管理 / 模板名。页面标题是"栏目名：模板名"这种格式，最后一级只取冒号后面那段 -->
<#assign crumbs = [{"name": "后台首页", "url": "/admin"}, (activeMenu == "template")?then({"name": "模板管理", "url": "/admin/template"}, {"name": "栏目管理", "url": "/admin/category"})]>
<#assign lastCrumb = pageTitle?contains("：")?then(pageTitle?split("：")[1], pageTitle)>
<#assign crumbs = crumbs + [{"name": lastCrumb, "url": ""}]>
<@layout.page title=pageTitle active=activeMenu crumbs=crumbs>
<div class="panel">
    <form class="form form-wide" method="post" action="${rc.contextPath}${saveUrl}">
        <div class="form-row">
            <label class="form-label" for="fileName">文件</label>
            <input class="form-input" id="fileName" type="text" value="${fileName}" disabled>
        </div>
        <div class="form-row">
            <label class="form-label" for="content">文件内容</label>
            <#-- 文本框开头的那个换行是故意留的：浏览器会吃掉开头的第一个换行，留一个给它吃，文件自己开头的换行才不会丢 -->
            <textarea class="form-textarea code-editor" id="content" name="content" spellcheck="false">
${fileContent}</textarea>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">保存</button>
            <a class="btn" href="${rc.contextPath}${backUrl}">返回</a>
        </div>
    </form>
</div>
</@layout.page>
