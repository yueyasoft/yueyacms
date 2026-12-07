<#-- 内容表单里的输入框。inputs 按栏目的字段定义逐个生成输入框；imagePicker 是单张图片的选择框（缩略图也用它）。 -->

<#-- 单张图片的选择框（见 cover-picker.js），和帝国、织梦的缩略图一栏一样：地址输入框里可以直接粘贴图片网址（外链），
     也可以点"上传图片"，传完把本站地址填进输入框；下面是预览。name 是随表单提交的名字，value 是已有图片的地址 -->
<#macro imagePicker name value hint="">
<div class="cover-picker" data-cover-picker data-base-path="${rc.contextPath}">
    <input type="file" accept="image/jpeg,image/png,image/gif,image/webp" hidden>
    <div class="cover-input">
        <input class="layui-input" type="text" name="${name}" value="${value}" maxlength="300" placeholder="https://" autocomplete="off" data-role="value">
        <button type="button" class="layui-btn layui-btn-primary" data-role="choose"><i class="layui-icon layui-icon-upload"></i> 上传图片</button>
        <button type="button" class="layui-btn layui-btn-primary layui-border-red" data-role="remove" hidden>删除</button>
    </div>
    <img class="cover-preview" data-role="preview" alt="图片预览" hidden>
    <div class="form-error" data-role="error" hidden></div>
    <#if hint?has_content>
    <div class="form-hint">${hint}</div>
    </#if>
</div>
</#macro>

<#-- 按栏目的字段定义生成输入框。fields 是字段列表；texts 是"字段英文代号 → 要填进输入框的文字"。
     输入框的名字是 field_ 加字段的英文代号 -->
<#macro inputs fields texts>
<#list fields as field>
<#local name = "field_" + field.code>
<#local value = texts[field.code]!"">
<#local type = field.fieldType.name()>
<div class="form-row">
    <label class="form-label" for="${name}">${field.name}<#if field.required><span class="form-required">（必填）</span></#if></label>
    <#if type == "TEXT">
    <input class="layui-input" id="${name}" name="${name}" type="text" value="${value}" maxlength="${field.maxLength}"<#if field.required> required</#if>>
    <#elseif type == "TEXTAREA">
    <textarea class="layui-textarea" id="${name}" name="${name}"<#if field.required> required</#if>>${value}</textarea>
    <#elseif type == "RICHTEXT">
    <div class="rich-editor" data-rich-editor>
        <div data-role="toolbar"></div>
        <div class="rich-editor-body" data-role="editor"></div>
        <textarea class="layui-textarea textarea-tall" id="${name}" name="${name}">${value}</textarea>
    </div>
    <#elseif type == "INTEGER">
    <input class="layui-input" id="${name}" name="${name}" type="number" step="1" value="${value}"<#if field.required> required</#if>>
    <#elseif type == "DECIMAL">
    <input class="layui-input" id="${name}" name="${name}" type="number" step="${field.inputStep}" value="${value}"<#if field.required> required</#if>>
    <#elseif type == "DATETIME">
    <input class="layui-input" id="${name}" name="${name}" type="text" value="${value}" data-datetime autocomplete="off"<#if field.required> required</#if>>
    <#elseif type == "IMAGE">
    <@imagePicker name=name value=value />
    <#elseif type == "IMAGES">
    <#-- 多张图片的选择框（见 image-list-picker.js）：上传本站图片，或者添加图片网址（外链，一次可以贴多个）。
         图片地址一行一个，放在隐藏的文本框里随表单提交 -->
    <div class="image-list-picker" data-image-list data-base-path="${rc.contextPath}">
        <textarea name="${name}" hidden>${value}</textarea>
        <input type="file" accept="image/jpeg,image/png,image/gif,image/webp" multiple hidden>
        <div class="image-list" data-role="list"></div>
        <div class="cover-actions">
            <button type="button" class="layui-btn layui-btn-primary" data-role="choose"><i class="layui-icon layui-icon-upload"></i> 上传图片</button>
            <button type="button" class="layui-btn layui-btn-primary" data-role="add-url"><i class="layui-icon layui-icon-link"></i> 添加网址</button>
        </div>
        <div class="form-error" data-role="error" hidden></div>
    </div>
    <#elseif type == "FILE">
    <#-- 附件选择框（见 file-picker.js）。文件的地址放在隐藏的输入框里随表单提交 -->
    <div class="file-picker" data-file-picker data-base-path="${rc.contextPath}">
        <input type="hidden" name="${name}" value="${value}">
        <input type="file" hidden>
        <a class="file-picker-link" data-role="link" target="_blank" hidden></a>
        <div class="cover-actions">
            <button type="button" class="layui-btn layui-btn-primary" data-role="choose">选择文件</button>
            <button type="button" class="layui-btn layui-btn-primary layui-border-red" data-role="remove" hidden>删除</button>
        </div>
        <div class="form-error" data-role="error" hidden></div>
    </div>
    <#elseif type == "URL">
    <input class="layui-input" id="${name}" name="${name}" type="url" value="${value}" maxlength="500" placeholder="https://"<#if field.required> required</#if>>
    <#elseif type == "SELECT">
    <#-- 下拉框由 Layui 画，原来的被藏起来，不能再用浏览器的必填检查（藏起来的必填框没选会让表单点了没反应）；必填由程序检查 -->
    <select class="layui-select" id="${name}" name="${name}" lay-search>
        <option value="">请选择</option>
        <#list field.optionList as option>
        <option value="${option}"<#if option == value> selected</#if>>${option}</option>
        </#list>
        <#-- 已经保存的值如果后来从选项里删掉了，仍然列出来，免得一打开表单就把它弄丢 -->
        <#if value?has_content && !field.optionList?seq_contains(value)>
        <option value="${value}" selected>${value}（这个选项已不在可选范围内）</option>
        </#if>
    </select>
    </#if>
    <#if field.hint?has_content>
    <div class="form-hint">${field.hint}</div>
    </#if>
</div>
</#list>
</#macro>
