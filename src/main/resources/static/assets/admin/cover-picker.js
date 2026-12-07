/*
 * 单张图片选择框（缩略图、单张图片字段）：地址输入框 + 上传 + 删除 + 预览。
 * 输入框里可以直接粘贴图片网址（外链，以 http:// 或 https:// 开头），也可以点"上传图片"传本站，传完把本站地址填进输入框。
 * 随表单提交的就是这个输入框。页面上带 data-cover-picker 的区域都会自动生效，里面的结构见 fields.ftlh 的 imagePicker。
 * 依赖 upload.js 里的 cmsUploadImage。
 */
(function () {
    /* 预览图的地址：外链原样用；本站上传的（/upload/ 开头）前面接上网站根路径 */
    function previewUrl(basePath, path) {
        return /^https?:\/\//i.test(path) ? path : basePath + path;
    }

    function setup(picker) {
        var basePath = picker.dataset.basePath || '';
        var valueInput = picker.querySelector('[data-role="value"]');
        var fileInput = picker.querySelector('input[type="file"]');
        var preview = picker.querySelector('[data-role="preview"]');
        var chooseButton = picker.querySelector('[data-role="choose"]');
        var removeButton = picker.querySelector('[data-role="remove"]');
        var errorBox = picker.querySelector('[data-role="error"]');
        var chooseText = chooseButton.innerHTML;

        function showError(message) {
            errorBox.textContent = message;
            errorBox.hidden = !message;
        }

        /* 按输入框里的地址刷新预览图和删除按钮 */
        function render() {
            var path = valueInput.value.trim();
            preview.hidden = !path;
            removeButton.hidden = !path;
            if (path) {
                preview.src = previewUrl(basePath, path);
            } else {
                preview.removeAttribute('src');
            }
        }

        /* 网址填错了、图片打不开：不显示预览 */
        preview.addEventListener('error', function () {
            preview.hidden = true;
        });

        valueInput.addEventListener('input', function () {
            showError('');
            render();
        });

        chooseButton.addEventListener('click', function () {
            fileInput.click();
        });

        removeButton.addEventListener('click', function () {
            valueInput.value = '';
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
                var result = await window.cmsUploadImage(file, function (percent) {
                    chooseButton.textContent = '上传中 ' + percent + '%';
                });
                valueInput.value = result.path;
            } catch (e) {
                showError(e.message);
            }
            chooseButton.disabled = false;
            chooseButton.innerHTML = chooseText;
            render();
        });

        render();
    }

    document.querySelectorAll('[data-cover-picker]').forEach(setup);
})();
