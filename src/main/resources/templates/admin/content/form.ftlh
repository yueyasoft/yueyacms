<#import "/admin/layout.ftlh" as layout>
<#import "/admin/content/fields.ftlh" as categoryFields>
<#assign isNew = !(content.id??)>
<#assign baseUrl = rc.contextPath + "/admin/content/" + category.id>
<@layout.page title=isNew?then("新增", "修改") + category.name active="content"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "内容管理", "url": "/admin/content"}, {"name": category.name, "url": "/admin/content/" + category.id?c}, {"name": (isNew?then("新增", "修改") + category.name), "url": ""}]>
<#-- 照 WordPress 写文章页排：左边宽栏放写的东西（标题、副标题、栏目字段、搜索引擎设置），
     右边窄栏放设置（发布、缩略图、标签、其他），发布那张卡片往下滚时一直留在屏幕上。屏幕窄时右栏排到下面。
     表单由 Layui 渲染（勾选框）；日期时间框带 data-datetime，由 admin.js 接上日期选择器 -->
<form class="layui-form" method="post" action="${baseUrl}/save">
    <#if !isNew>
    <input type="hidden" name="id" value="${content.id}">
    </#if>
    <div class="layui-row layui-col-space15 post-layout">
        <div class="layui-col-md9">
            <div class="layui-card">
                <div class="layui-card-body">
                    <div class="form-row">
                        <input class="layui-input post-title" name="title" type="text" value="${content.title!}" maxlength="50" placeholder="在此输入标题" aria-label="标题" required>
                    </div>
                    <div class="form-row">
                        <input class="layui-input" name="subtitle" type="text" value="${content.subtitle!}" maxlength="15" placeholder="副标题" aria-label="副标题">
                    </div>
                    <#-- 这个栏目类型自己的那些项目（正文、图集、型号、价格……），按类型定好的逐个生成输入框 -->
                    <@categoryFields.inputs fields=fields texts=fieldTexts />
                </div>
            </div>

            <div class="layui-card">
                <div class="layui-card-header">搜索引擎设置</div>
                <div class="layui-card-body">
                    <div class="form-row">
                        <label class="form-label" for="keywords">关键词</label>
                        <input class="layui-input" id="keywords" name="keywords" type="text" value="${content.keywords!}" maxlength="300">
                    </div>
                    <div class="form-row">
                        <label class="form-label" for="description">描述</label>
                        <textarea class="layui-textarea" id="description" name="description" maxlength="500">${content.description!}</textarea>
                    </div>
                </div>
            </div>
        </div>

        <div class="layui-col-md3 post-side">
            <div class="layui-card post-publish">
                <div class="layui-card-header">发布</div>
                <div class="layui-card-body">
                    <#if !isNew>
                    <div class="post-status">
                        <div>状态：<span class="<#if content.published>layui-badge layui-bg-green<#elseif content.pending>layui-badge layui-bg-orange<#else>layui-badge-rim</#if>">${content.statusText}</span></div>
                        <#if content.updatedAt??><div>最后修改：${content.updatedAtText}</div></#if>
                    </div>
                    </#if>
                    <div class="form-row">
                        <label class="form-label" for="publishAt">发布时间</label>
                        <input class="layui-input" id="publishAt" name="publishAt" type="text" value="${content.publishAtInput}" data-datetime autocomplete="off">
                    </div>
                    <div class="form-row">
                        <label class="form-label" for="sort">排序</label>
                        <input class="layui-input" id="sort" name="sort" type="number" value="${content.sort}" required>
                    </div>
                    <div class="form-row check-group">
                        <input type="checkbox" name="top" value="true" title="置顶"<#if content.top> checked</#if>>
                        <input type="checkbox" name="recommend" value="true" title="推荐"<#if content.recommend> checked</#if>>
                        <input type="checkbox" name="headline" value="true" title="头条"<#if content.headline> checked</#if>>
                    </div>
                    <#-- 要审核的人："发布"是"提交审核"；已经是待审核的不用再提交，只有保存 -->
                    <div class="post-actions">
                        <button type="submit" name="action" value="save" class="layui-btn<#if !(content.published || (needReview && content.pending))> layui-btn-primary</#if>">${isNew?then("存为草稿", "保存")}</button>
                        <#if !content.published && !(needReview && content.pending)>
                        <button type="submit" name="action" value="publish" class="layui-btn"><#if needReview>${isNew?then("提交审核", "保存并提交审核")}<#else>${isNew?then("发布", "保存并发布")}</#if></button>
                        </#if>
                    </div>
                    <a class="post-back" href="${baseUrl}"><i class="layui-icon layui-icon-left"></i> 返回列表</a>
                </div>
            </div>

            <div class="layui-card">
                <div class="layui-card-header">缩略图</div>
                <div class="layui-card-body">
                    <@categoryFields.imagePicker name="cover" value=content.cover!"" />
                </div>
            </div>

            <div class="layui-card">
                <div class="layui-card-header">标签</div>
                <div class="layui-card-body">
                    <input class="layui-input" name="tags" type="text" value="${tagText}" aria-label="标签">
                </div>
            </div>

            <div class="layui-card">
                <div class="layui-card-header">其他</div>
                <div class="layui-card-body">
                    <div class="form-row">
                        <label class="form-label" for="author">作者</label>
                        <input class="layui-input" id="author" name="author" type="text" value="${content.author!}" maxlength="50">
                    </div>
                    <div class="form-row">
                        <label class="form-label" for="source">来源</label>
                        <input class="layui-input" id="source" name="source" type="text" value="${content.source!}" maxlength="100">
                    </div>
                    <div class="form-row">
                        <label class="form-label" for="sourceUrl">来源网址</label>
                        <input class="layui-input" id="sourceUrl" name="sourceUrl" type="url" value="${content.sourceUrl!}" maxlength="500" placeholder="https://">
                    </div>
                </div>
            </div>
        </div>
    </div>
</form>
<link rel="stylesheet" href="${rc.contextPath}/assets/wangeditor/style.css">
<script src="${rc.contextPath}/assets/wangeditor/index.js"></script>
<script src="${rc.contextPath}/assets/admin/upload.js" data-upload-url="${rc.contextPath}/admin/upload/image" data-file-url="${rc.contextPath}/admin/upload/file"></script>
<script src="${rc.contextPath}/assets/admin/cover-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/image-list-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/file-picker.js"></script>
<script src="${rc.contextPath}/assets/admin/rich-editor.js"></script>
</@layout.page>
