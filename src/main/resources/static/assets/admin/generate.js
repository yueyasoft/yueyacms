/*
 * "生成静态"页面上的进度显示：每隔一秒去问一次进度，把任务名称、进度条、已生成多少个文件、出错的页面显示出来；
 * 任务做完以后就不再问了。
 */
(function () {
    var box = document.getElementById('generateStatus');
    if (!box) {
        return;
    }
    var title = box.querySelector('[data-role=title]');
    /* 进度条用 Layui 的样子（layui-progress），宽度和百分比由这里直接写上 */
    var bar = box.querySelector('[data-role=bar]');
    var percentText = box.querySelector('[data-role=percent]');
    var text = box.querySelector('[data-role=text]');
    var errors = box.querySelector('[data-role=errors]');
    var INTERVAL = 1000;

    function show(status) {
        if (!status.exists) {
            box.hidden = true;
            return;
        }
        box.hidden = false;
        title.textContent = status.name + (status.running ? '，正在生成……' : '，已完成');
        var percent = status.total > 0 ? Math.min(100, Math.round(status.pages * 100 / status.total)) : 0;
        var shown = (status.running ? percent : 100) + '%';
        bar.style.width = shown;
        percentText.textContent = shown;
        var line = '已生成 ' + status.pages + ' 个文件';
        if (status.running) {
            line += '，一共约 ' + status.total + ' 个';
            if (status.stage) {
                line += '，正在做：' + status.stage;
            }
        }
        line += '，用时 ' + status.seconds + ' 秒';
        if (status.errorCount > 0) {
            line += '。有 ' + status.errorCount + ' 个没有生成出来，网站上还是原来的样子，原因见下面';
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
