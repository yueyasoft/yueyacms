/*
 * 附件选择框：选一个文件上传，上传后显示一个能点开的链接，可以换、可以删。
 * 页面上带 data-file-picker 的区域都会自动生效，里面的结构见内容表单的字段模板（fields.ftlh）。
 * 文件的地址放在区域里那个隐藏的输入框里随表单提交。
 * 依赖 upload.js 里的 cmsUploadFile。
 */
(function () {
    function setup(picker) {
        var basePath = picker.dataset.basePath || '';
        var valueInput = picker.querySelector('input[type="hidden"]');
        var fileInput = picker.querySelector('input[type="file"]');
        var link = picker.querySelector('[data-role="link"]');
        var chooseButton = picker.querySelector('[data-role="choose"]');
        var removeButton = picker.querySelector('[data-role="remove"]');
        var errorBox = picker.querySelector('[data-role="error"]');

        function showError(message) {
            errorBox.textContent = message;
            errorBox.hidden = !message;
        }

        /* 刚上传的文件的名字；打开页面时就已经有的文件不知道名字 */
        var uploadedName = '';

        /* 按隐藏输入框里的地址刷新链接和按钮 */
        function render() {
            var path = valueInput.value;
            link.hidden = !path;
            removeButton.hidden = !path;
            if (path) {
                link.href = basePath + path;
                link.textContent = uploadedName || '已上传的文件（点击查看）';
            }
            chooseButton.textContent = path ? '换一个文件' : '选择文件';
        }

        chooseButton.addEventListener('click', function () {
            fileInput.click();
        });

        removeButton.addEventListener('click', function () {
            valueInput.value = '';
            uploadedName = '';
            showError('');
            render();
        });

        fileInput.addEventListener('change', async function () {
            var file = fileInput.files[0];
            fileInput.value = '';
            if (!file) {
                return;
            }
            showError('');
            chooseButton.disabled = true;
            chooseButton.textContent = '上传中…';
            try {
                var result = await window.cmsUploadFile(file, function (percent) {
                    chooseButton.textContent = '上传中 ' + percent + '%';
                });
                valueInput.value = result.path;
                uploadedName = result.name;
            } catch (e) {
                showError(e.message);
            }
            chooseButton.disabled = false;
            render();
        });

        render();
    }

    document.querySelectorAll('[data-file-picker]').forEach(setup);
})();
