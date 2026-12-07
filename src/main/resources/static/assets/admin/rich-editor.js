/*
 * 正文编辑器：把页面上带 data-rich-editor 的区域变成能排版、能插图的编辑器（wangEditor）。
 * 区域里要有：工具栏位置 [data-role="toolbar"]、编辑区位置 [data-role="editor"]、
 * 以及真正随表单提交的文本框 textarea。编辑器里的内容会随时同步到这个文本框。
 * 依赖 wangEditor 和 upload.js 里的 cmsUploadImage。
 */
(function () {
    /* 工具栏里不提供的功能：待办、视频、全屏 */
    var EXCLUDED_MENUS = ['todo', 'group-video', 'fullScreen'];

    /* 文本框里的正文由服务器整理过，一定是带排版标记的内容（纯文字已变成段落），可以直接交给编辑器 */
    function setup(area) {
        var textarea = area.querySelector('textarea');
        var toolbarBox = area.querySelector('[data-role="toolbar"]');
        var editorBox = area.querySelector('[data-role="editor"]');

        /* 把编辑器里的内容写回文本框，表单提交的就是它 */
        function sync(current) {
            textarea.value = current.isEmpty() ? '' : current.getHtml();
        }

        var editor = window.wangEditor.createEditor({
            selector: editorBox,
            html: textarea.value,
            mode: 'default',
            config: {
                placeholder: '请输入正文',
                onChange: sync,
                MENU_CONF: {
                    uploadImage: {
                        customUpload: async function (file, insertImage) {
                            try {
                                var result = await window.cmsUploadImage(file);
                                insertImage(result.url, file.name, '');
                            } catch (e) {
                                var message = e.message;
                                layui.use('layer', function () {
                                    layui.layer.msg(message, { icon: 2 });
                                });
                            }
                        }
                    }
                }
            }
        });
        window.wangEditor.createToolbar({
            editor: editor,
            selector: toolbarBox,
            mode: 'default',
            config: { excludeKeys: EXCLUDED_MENUS }
        });

        /* 编辑器成功建好后才隐藏原来的文本框；万一编辑器出错，文本框还在，照样能写 */
        textarea.hidden = true;
        area.classList.add('rich-editor-ready');
    }

    if (window.wangEditor) {
        document.querySelectorAll('[data-rich-editor]').forEach(setup);
    }
})();
