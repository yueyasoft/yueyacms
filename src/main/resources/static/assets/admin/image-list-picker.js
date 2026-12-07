/*
 * 多张图片选择框（图集、截图）：一次选多张上传，或者添加图片网址（外链，一行一个，一次可以贴多个）；
 * 逐张预览、往前挪、删除。
 * 页面上带 data-image-list 的区域都会自动生效，里面的结构见内容表单的字段模板（fields.ftlh）。
 * 图片的地址一行一个，放在区域里那个隐藏的 textarea 里随表单提交。
 * 依赖 upload.js 里的 cmsUploadImage，添加网址的输入框用 Layui 的弹层。
 */
(function () {
    var MAX_COUNT = 50;
    /* 外链地址最长多少个字，和程序里检查的一样（FileSource.EXTERNAL_URL_MAX_LENGTH） */
    var URL_MAX_LENGTH = 300;
    var EXTERNAL = /^https?:\/\/\S+$/i;

    /* 预览图的地址：外链原样用；本站上传的（/upload/ 开头）前面接上网站根路径 */
    function previewUrl(basePath, path) {
        return /^https?:\/\//i.test(path) ? path : basePath + path;
    }

    function setup(picker) {
        var basePath = picker.dataset.basePath || '';
        var valueBox = picker.querySelector('textarea');
        var fileInput = picker.querySelector('input[type="file"]');
        var list = picker.querySelector('[data-role="list"]');
        var chooseButton = picker.querySelector('[data-role="choose"]');
        var addUrlButton = picker.querySelector('[data-role="add-url"]');
        var errorBox = picker.querySelector('[data-role="error"]');
        var chooseText = chooseButton.innerHTML;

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

        /* 每张图下面的小按钮（Layui 超小按钮），danger 为真时是红色的 */
        function button(text, danger, onClick) {
            var element = document.createElement('button');
            element.type = 'button';
            element.className = 'layui-btn layui-btn-xs ' + (danger ? 'layui-btn-danger' : 'layui-btn-primary');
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
                image.src = previewUrl(basePath, path);
                image.alt = '';
                item.appendChild(image);
                var actions = document.createElement('div');
                actions.className = 'image-list-actions';
                if (index > 0) {
                    actions.appendChild(button('前移', false, function () {
                        var current = readPaths();
                        current.splice(index - 1, 0, current.splice(index, 1)[0]);
                        writePaths(current);
                    }));
                }
                actions.appendChild(button('删除', true, function () {
                    var current = readPaths();
                    current.splice(index, 1);
                    showError('');
                    writePaths(current);
                }));
                item.appendChild(actions);
                list.appendChild(item);
            });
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
                var counter = '上传中（' + (i + 1) + '/' + files.length + '）';
                chooseButton.textContent = counter + '…';
                try {
                    var result = await window.cmsUploadImage(files[i], function (percent) {
                        chooseButton.textContent = counter + ' ' + percent + '%';
                    });
                    valueBox.value = readPaths().concat(result.path).join('\n');
                } catch (e) {
                    failures.push(files[i].name + '：' + e.message);
                }
            }
            chooseButton.disabled = false;
            chooseButton.innerHTML = chooseText;
            showError(failures.join('；'));
            render();
        });

        /* 添加网址：弹出多行输入框，一行一个；不是 http:// 或 https:// 开头的、太长的、重复的不加，告诉用户 */
        addUrlButton.addEventListener('click', function () {
            layui.use('layer', function () {
                var layer = layui.layer;
                layer.prompt({ title: '图片网址，一行一个', formType: 2, area: ['480px', '200px'], maxlength: 20000 },
                    function (text, index) {
                        var current = readPaths();
                        var failures = [];
                        text.split('\n').map(function (line) {
                            return line.trim();
                        }).filter(function (line) {
                            return line;
                        }).forEach(function (url) {
                            if (!EXTERNAL.test(url) || url.length > URL_MAX_LENGTH) {
                                failures.push(url + '：不是完整的图片网址');
                            } else if (current.indexOf(url) >= 0) {
                                return;
                            } else if (current.length >= MAX_COUNT) {
                                failures.push('最多 ' + MAX_COUNT + ' 张图片，多出来的没有加');
                            } else {
                                current.push(url);
                            }
                        });
                        layer.close(index);
                        writePaths(current);
                        showError(failures.filter(function (message, i, all) {
                            return all.indexOf(message) === i;
                        }).join('；'));
                    });
            });
        });

        render();
    }

    document.querySelectorAll('[data-image-list]').forEach(setup);
})();
