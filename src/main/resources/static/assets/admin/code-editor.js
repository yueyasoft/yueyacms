/*
 * 改模板、改样式用的代码编辑器：把页面上带 data-code-editor 的文本框换成 Ace 编辑器（和宝塔面板在线编辑文件一样）。
 * 有行号、语法着色、Ctrl+F 搜索替换、Tab 缩进、括号配对、代码折叠，Ctrl+S 保存。
 * 按 data-file 的文件名定着色规则：.css 用 CSS，别的（.ftlh 模板）用 FreeMarker。
 * 文本框还是随表单提交的那个：编辑器里一改就写回文本框，只是把它藏起来。编辑器没加载出来时，文本框照样能改。
 * Ace 的文件放在 data-ace-path 指的文件夹里（assets/ace），着色规则、搜索框用到时从那里取，不从外网加载。
 */
(function () {
    var acePath = document.currentScript.dataset.acePath;
    if (!window.ace) {
        return;
    }
    window.ace.config.set('basePath', acePath);

    document.querySelectorAll('textarea[data-code-editor]').forEach(function (textarea) {
        var box = document.createElement('div');
        box.className = 'code-editor-box';
        textarea.parentNode.insertBefore(box, textarea);

        var editor = window.ace.edit(box, {
            value: textarea.value,
            mode: /\.css$/i.test(textarea.dataset.file || '') ? 'ace/mode/css' : 'ace/mode/ftl',
            fontSize: 13,
            tabSize: 4,
            useSoftTabs: true,
            showPrintMargin: false,
            // CSS 的语法检查要另外加载一个后台脚本，没放进来，关掉
            useWorker: false
        });
        editor.session.on('change', function () {
            textarea.value = editor.getValue();
        });
        editor.commands.addCommand({
            name: 'save',
            bindKey: { win: 'Ctrl-S', mac: 'Command-S' },
            exec: function () {
                var form = textarea.form;
                if (form.requestSubmit) {
                    form.requestSubmit();
                } else {
                    form.submit();
                }
            }
        });

        // 编辑器建好后才藏起原来的文本框；万一上面出错，文本框还在，照样能改
        textarea.hidden = true;
        editor.focus();
    });
})();
