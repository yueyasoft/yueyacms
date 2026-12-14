/*
 * "生成静态"页面上的进度显示：每隔一秒去问一次进度。
 * 正在生成时显示一行字和进度条；做完以后进度条收起来，只剩一行结果；有出错的页面才把清单列出来。
 * 任务做完以后就不再问了。
 */
(function () {
    var box = document.getElementById('generateStatus');
    if (!box) {
        return;
    }
    var text = box.querySelector('[data-role=text]');
    /* 进度条用 Layui 的样子（layui-progress），宽度由这里直接写上 */
    var progress = box.querySelector('[data-role=progress]');
    var bar = box.querySelector('[data-role=bar]');
    var errors = box.querySelector('[data-role=errors]');
    var INTERVAL = 1000;

    function show(status) {
        if (!status.exists) {
            box.hidden = true;
            return;
        }
        box.hidden = false;
        progress.hidden = !status.running;
        var line;
        if (status.running) {
            var percent = status.total > 0 ? Math.min(100, Math.round(status.pages * 100 / status.total)) : 0;
            bar.style.width = percent + '%';
            line = status.name + '，正在生成 ' + percent + '%，已生成 ' + status.pages + ' 个文件，一共约 '
                + status.total + ' 个';
            if (status.stage) {
                line += '，正在做：' + status.stage;
            }
        } else {
            line = status.name + '，已完成，已生成 ' + status.pages + ' 个文件';
        }
        line += '，用时 ' + status.seconds + ' 秒';
        if (status.errorCount > 0) {
            line += '。有 ' + status.errorCount + ' 个没有生成出来：';
        }
        text.textContent = line;
        errors.innerHTML = '';
        status.errors.forEach(function (message) {
            var item = document.createElement('li');
            item.textContent = message;
            errors.appendChild(item);
        });
    }

    function ask() {
        fetch(box.dataset.statusUrl, { headers: { 'Accept': 'application/json' } })
            .then(function (response) {
                return response.ok ? response.json() : null;
            })
            .then(function (status) {
                if (!status) {
                    return;
                }
                show(status);
                if (status.exists && status.running) {
                    setTimeout(ask, INTERVAL);
                }
            })
            .catch(function () {
                /* 这一次没问到（比如网络断了一下），过一会儿再问 */
                setTimeout(ask, INTERVAL * 3);
            });
    }

    ask();
})();
