/*
 * 缩略图选择框：选图片、上传、预览、删除。
 * 页面上带 data-cover-picker 的区域都会自动生效，里面的结构见写文章页。
 * 依赖 upload.js 里的 cmsUploadImage。
 */
(function () {
    function setup(picker) {
        var basePath = picker.dataset.basePath || '';
        var valueInput = picker.querySelector('input[type="hidden"]');
        var fileInput = picker.querySelector('input[type="file"]');
        var preview = picker.querySelector('[data-role="preview"]');
        var chooseButton = picker.querySelector('[data-role="choose"]');
        var removeButton = picker.querySelector('[data-role="remove"]');
        var errorBox = picker.querySelector('[data-role="error"]');

        function showError(message) {
            errorBox.textContent = message;
            errorBox.hidden = !message;
        }

        /* 按隐藏输入框里的地址刷新预览图和按钮文字 */
        function render() {
            var path = valueInput.value;
            preview.hidden = !path;
            removeButton.hidden = !path;
            if (path) {
                preview.src = basePath + path;
            } else {
                preview.removeAttribute('src');
            }
            chooseButton.textContent = path ? '更换图片' : '选择图片';
        }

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
                var result = await window.cmsUploadImage(file);
                valueInput.value = result.path;
            } catch (e) {
                showError(e.message);
            }
            chooseButton.disabled = false;
            render();
        });

        render();
    }

    document.querySelectorAll('[data-cover-picker]').forEach(setup);
})();
