<#import "/admin/layout.ftlh" as layout>
<#import "/admin/content/fields.ftlh" as categoryFields>
<#assign isNew = !(content.id??)>
<#assign baseUrl = rc.contextPath + "/admin/content/" + category.id>
<#-- 「其他设置」这一块平时折起来；里面已经填了东西的话就默认展开 -->
<#assign otherFilled = content.author?? || content.source?? || content.sourceUrl?? || content.recommend || content.headline || content.top || content.sort != 0>
<@layout.page title=isNew?then("新增", "修改") + category.name active="content"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "内容管理", "url": "/admin/content"}, {"name": category.name, "url": "/admin/content/" + category.id?c}, {"name": (isNew?then("新增", "修改") + category.name), "url": ""}]>
<div class="panel">
    <form class="form form-wide" method="post" action="${baseUrl}/save">
        <#if !isNew>
        <input type="hidden" name="id" value="${content.id}">
        </#if>
        <#-- 每个发布页面最上面固定这六行，顺序不能动：标题、关键词、描述、副标题、缩略图、标签 -->
        <div class="form-row">
            <label class="form-label" for="title">标题</label>
            <input class="form-input" id="title" name="title" type="text" value="${content.title!}" maxlength="50" required>
        </div>
        <div class="form-row">
            <label class="form-label" for="keywords">关键词</label>
            <input class="form-input" id="keywords" name="keywords" type="text" value="${content.keywords!}" maxlength="300">
        </div>
        <div class="form-row">
            <label class="form-label" for="description">描述</label>
            <textarea class="form-textarea" id="description" name="description" maxlength="500">${content.description!}</textarea>
        </div>
        <div class="form-row">
            <label class="form-label" for="subtitle">副标题</label>
            <input class="form-input" id="subtitle" name="subtitle" type="text" value="${content.subtitle!}" maxlength="15">
        </div>
        <div class="form-row">
            <label class="form-label">缩略图</label>
            <@categoryFields.imagePicker name="cover" value=content.cover!"" />
        </div>
        <div class="form-row">
            <label class="form-label" for="tags">标签</label>
            <input class="form-input" id="tags" name="tags" type="text" value="${tagText}">
        </div>
        <#-- 这个栏目类型自己的那些项目，按类型定好的逐个生成输入框 -->
        <@categoryFields.inputs fields=fields texts=fieldTexts />

        <details class="form-section"<#if otherFilled> open</#if>>
            <summary>其他设置</summary>
            <div class="form-row">
                <label class="form-label" for="author">作者</label>
                <input class="form-input" id="author" name="author" type="text" value="${content.author!}" maxlength="50">
            </div>
            <div class="form-row">
                <label class="form-label" for="source">来源</label>
                <input class="form-input" id="source" name="source" type="text" value="${content.source!}" maxlength="100">
            </div>
            <div class="form-row">
                <label class="form-label" for="sourceUrl">来源网址</label>
                <input class="form-input" id="sourceUrl" name="sourceUrl" type="url" value="${content.sourceUrl!}" maxlength="500" placeholder="https://">
            </div>
            <div class="form-row">
                <label class="form-label" for="publishAt">发布时间</label>
                <input class="form-input" id="publishAt" name="publishAt" type="datetime-local" value="${content.publishAtInput}">
            </div>
            <div class="form-row">
                <label class="form-label" for="sort">排序</label>
                <input class="form-input" id="sort" name="sort" type="number" value="${content.sort}" required>
            </div>
            <div class="form-row check-group">
                <label>
                    <input type="checkbox" name="top" value="true"<#if content.top> checked</#if>>
                    置顶
                </label>
                <label>
                    <input type="checkbox" name="recommend" value="true"<#if content.recommend> checked</#if>>
                    推荐
                </label>
                <label>
                    <input type="checkbox" name="headline" value="true"<#if content.headline> checked</#if>>
                    头条
                </label>
            </div>
        </details>

        <#if !isNew>
        <div class="form-row">当前状态：${content.statusText}<#if content.updatedAt??>，最后修改于 ${content.updatedAtText}</#if></div>
        </#if>
        <#-- 要审核的人："发布"是"提交审核"；已经是待审核的不用再提交，只有保存 -->
        <div class="form-actions">
            <button type="submit" name="action" value="save" class="btn<#if content.published || (needReview && content.pending)> btn-primary</#if>">${isNew?then("存为草稿", "保存")}</button>
            <#if !content.published && !(needReview && content.pending)>
            <button type="submit" name="action" value="publish" class="btn btn-primary"><#if needReview>${isNew?then("提交审核", "保存并提交审核")}<#else>${isNew?then("发布", "保存并发布")}</#if></button>
            </#if>
            <a class="btn" href="${baseUrl}">返回</a>
        </div>
    </form>
</div>
<link rel="stylesheet" href="${rc.contextPath}/assets/wangeditor/style.css">
<script src="${rc.contextPath}/assets/wangeditor/index.js"></script>
<script src="${rc.contextPath}/assets/admin/upload.js" data-upload-url="${rc.contextPath}/admin/upload/image" data-file-url="${rc.contextPath}/admin/upload/file"></script>
<script src="${rc.contextPath}/assets/admin/cover-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/image-list-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/file-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/rich-editor.js"></script>
</@layout.page>
