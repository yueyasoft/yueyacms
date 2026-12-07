<#-- 单页栏目（功能介绍、价格、下载、联系我们这类）的单页模板。
     单页栏目不发内容：这个栏目页打开就是这里写的东西，所以整页版面直接写在这里，不分页、不列内容。
     category 是当前栏目。要放别的内容，用 contentList 标签取，例如：
     <@contentList category="xinwen" order="latest" count=5 ; items><#list items as item><a href="${urls.content(item)}">${item.title}</a></#list></@contentList> -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=(category.parent.id)!category.id>
<@layout.breadcrumb category=category />
<h1 class="section-title">${category.name}</h1>
<div class="article">
    <p>这一页的内容直接写在「单页模板」里：到栏目管理点这个栏目的「单页模板」，把这段示范文字换成自己的内容，保存后到「生成静态」点这个栏目的「生成栏目页」，网站上就变了。</p>
</div>
</@layout.page>
