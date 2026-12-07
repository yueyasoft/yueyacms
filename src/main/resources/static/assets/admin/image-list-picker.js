/*
 * 多张图片选择框：一次选多张上传、逐张预览、往前挪、删除。
 * 页面上带 data-image-list 的区域都会自动生效，里面的结构见内容表单的字段模板（fields.ftlh）。
 * 图片的地址一行一个，放在区域里那个隐藏的 textarea 里随表单提交。
 * 依赖 upload.js 里的 cmsUploadImage。
 */
(function () {
    var MAX_COUNT = 50;

    function setup(picker) {
        var basePath = picker.dataset.basePath || '';
        var valueBox = picker.querySelector('textarea');
        var fileInput = picker.querySelector('input[type="file"]');
        var list = picker.querySelector('[data-role="list"]');
        var chooseButton = picker.querySelector('[data-role="choose"]');
        var errorBox = picker.querySelector('[data-role="error"]');

        function readPaths() {
            return valueBox.value.split('\n').map(function (line) {
                return line.trim();
            }).filter(function (line) {
                return line;
            });
        }

        function writePaths(paths) {
            valueBox.value = paths.join('\n');
            render();
        }

        function showError(message) {
            errorBox.textContent = message;
            errorBox.hidden = !message;
        }

        function button(text, extraClass, onClick) {
            var element = document.createElement('button');
            element.type = 'button';
            element.className = 'link-button' + (extraClass ? ' ' + extraClass : '');
            element.textContent = text;
            element.addEventListener('click', onClick);
            return element;
        }

        /* 按隐藏文本框里的地址重新画出所有图片 */
        function render() {
            var paths = readPaths();
            list.textContent = '';
            paths.forEach(function (path, index) {
                var item = document.createElement('div');
                item.className = 'image-list-item';
                var image = document.createElement('img');
                image.src = basePath + path;
                image.alt = '';
                item.appendChild(image);
                var actions = document.createElement('div');
                actions.className = 'image-list-actions';
                if (index > 0) {
                    actions.appendChild(button('前移', '', function () {
                        var current = readPaths();
                        current.splice(index - 1, 0, current.splice(index, 1)[0]);
                        writePaths(current);
                    }));
                }
                actions.appendChild(button('删除', 'danger', function () {
                    var current = readPaths();
                    current.splice(index, 1);
                    showError('');
                    writePaths(current);
                }));
                item.appendChild(actions);
                list.appendChild(item);
            });
            chooseButton.textContent = paths.length ? '继续添加图片' : '添加图片';
        }

        chooseButton.addEventListener('click', function () {
            fileInput.click();
        });

        fileInput.addEventListener('change', async function () {
            var files = Array.prototype.slice.call(fileInput.files);
            fileInput.value = '';
            if (!files.length) {
                return;
            }
            showError('');
            chooseButton.disabled = true;
            var failures = [];
            for (var i = 0; i < files.length; i++) {
                if (readPaths().length >= MAX_COUNT) {
                    failures.push('最多 ' + MAX_COUNT + ' 张图片，多出来的没有上传');
                    break;
                }
                chooseButton.textContent = '上传中（' + (i + 1) + '/' + files.length + '）…';
                try {
                    var result = await window.cmsUploadImage(files[i]);
                    valueBox.value = readPaths().concat(result.path).join('\n');
                } catch (e) {
                    failures.push(files[i].name + '：' + e.message);
                }
            }
            chooseButton.disabled = false;
            showError(failures.join('；'));
            render();
        });

        render();
    }

    document.querySelectorAll('[data-image-list]').forEach(setup);
})();
