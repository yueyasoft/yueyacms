/*
 * 真实访客页。五块各向 data-url 下面的一个地址要数：
 * 时段分布 /hours（选的那一天）、趋势图 /trend（最近多少天）、今昨对比 /compare、访问日志 /log（第几页）、明细 /detail。
 * 点查询、换天数、翻页、换明细的页签或时间范围，只重新要那一块；点刷新五块都重新要。
 */
layui.use(['layer', 'laydate'], function () {
    var stat = window.cmsStat;
    var page = document.getElementById('statVisitor');
    var url = page.dataset.url;
    var log = page.querySelector('[data-role=log]');
    var logPager = page.querySelector('[data-role=pager]');
    var logPage = 1;
    var detail = page.querySelector('[data-role=detail]');
    var dateInput = document.getElementById('visitorDate');
    /* 横轴固定是 24 个钟点；今天还没到的钟点没有数，线和柱子画到现在为止 */
    var HOURS = [];
    for (var hour = 0; hour < 24; hour++) {
        HOURS.push((hour < 10 ? '0' : '') + hour + ':00');
    }

    var drawHours = stat.chart(page.querySelector('[data-role=hours]'), [
        { key: 'ip', name: 'IP', bar: true },
        { key: 'uv', name: 'UV', bar: true },
        { key: 'pv', name: 'PV', bar: true }
    ]);
    var drawTrend = stat.chart(page.querySelector('[data-role=trend]'), [
        { key: 'ip', name: 'IP' },
        { key: 'pv', name: 'PV', off: true },
        { key: 'uv', name: 'UV', off: true },
        { key: 'newIp', name: '新IP', off: true },
        { key: 'oldIp', name: '老IP', off: true },
        { key: 'newUv', name: '新用户', off: true },
        { key: 'oldUv', name: '老用户', off: true }
    ]);
    var drawCompare = stat.chart(page.querySelector('[data-role=compare]'), [
        { key: 'todayIp', name: '今日IP', area: true },
        { key: 'yesterdayIp', name: '昨日IP', dashed: true },
        { key: 'todayUv', name: '今日UV', off: true },
        { key: 'yesterdayUv', name: '昨日UV', dashed: true, off: true }
    ]);

    layui.laydate.render({
        elem: dateInput,
        min: page.dataset.earliest,
        max: page.dataset.today,
        value: page.dataset.today,
        btns: ['now', 'confirm']
    });

    var days = stat.switcher(page.querySelector('[data-role=days]'), function (value) {
        days = value;
        loadTrend();
    });
    var tab = stat.switcher(page.querySelector('[data-role=tab]'), function (value) {
        tab = value;
        loadDetail();
    });
    var range = stat.switcher(page.querySelector('[data-role=range]'), function (value) {
        range = value;
        loadDetail();
    });

    function showLog(data) {
        log.innerHTML = '';
        if (!data.rows.length) {
            log.appendChild(stat.emptyRow(6));
        }
        data.rows.forEach(function (visit) {
            var system = [visit.os, visit.browser].filter(Boolean).join(' / ');
            var regionTips = [visit.region, visit.isp].filter(Boolean).join('\n');
            var deviceTips = [visit.userAgent, visit.screen ? '分辨率 ' + visit.screen : ''].filter(Boolean).join('\n');
            /* 时间是"年月日 时分秒"：上面一行时分秒，下面一行年月日 */
            var time = visit.time.split(' ');
            log.appendChild(stat.row([
                stat.pair(time[1], time[0]),
                stat.pair(visit.region, visit.isp, '', regionTips),
                stat.cell(visit.source, '', visit.referer),
                stat.pair(visit.title, visit.url),
                stat.pair(visit.device, system, '', deviceTips),
                stat.cell(visit.ip, '', visit.ip)
            ]));
        });
        stat.pager(logPager, data, function (number) {
            logPage = number;
            loadLog();
        });
    }

    /** 明细里的一块表 */
    function section(data) {
        var column = document.createElement('div');
        column.className = 'stat-section';
        var title = document.createElement('div');
        title.className = 'stat-section-title';
        title.textContent = data.title;
        var table = document.createElement('table');
        table.className = 'layui-table stat-table stat-detail';
        table.setAttribute('lay-even', '');
        var head = document.createElement('tr');
        [[data.nameTitle, ''], ['浏览量', 'stat-num'], ['访客数', 'stat-num'], ['IP 数', 'stat-num'],
            ['占比', 'stat-num']].forEach(function (item) {
            var th = document.createElement('th');
            th.textContent = item[0];
            th.className = item[1];
            head.appendChild(th);
        });
        var thead = document.createElement('thead');
        thead.appendChild(head);
        var body = document.createElement('tbody');
        if (!data.rows.length) {
            body.appendChild(stat.emptyRow(5));
        }
        data.rows.forEach(function (item) {
            var share = data.base > 0 ? (item.pv * 100 / data.base).toFixed(1) + '%' : '';
            body.appendChild(stat.row([
                stat.pair(item.label, item.name, 'stat-url'),
                stat.cell(item.pv, 'stat-num'),
                stat.cell(item.uv, 'stat-num'),
                stat.cell(item.ip, 'stat-num'),
                stat.cell(share, 'stat-num')
            ]));
        });
        table.appendChild(thead);
        table.appendChild(body);
        column.appendChild(title);
        column.appendChild(table);
        return column;
    }

    function loadHours() {
        stat.get(url + '/hours', { date: dateInput.value }, function (points) {
            drawHours(HOURS, {
                ip: stat.column(points, 'ip'),
                uv: stat.column(points, 'uv'),
                pv: stat.column(points, 'pv')
            });
        });
    }

    function loadTrend() {
        stat.get(url + '/trend', { days: days }, function (points) {
            var columns = {};
            ['ip', 'pv', 'uv', 'newIp', 'oldIp', 'newUv', 'oldUv'].forEach(function (key) {
                columns[key] = stat.column(points, key);
            });
            drawTrend(stat.column(points, 'day'), columns);
        });
    }

    function loadCompare() {
        stat.get(url + '/compare', {}, function (data) {
            drawCompare(HOURS, {
                todayIp: stat.column(data.today, 'ip'),
                yesterdayIp: stat.column(data.yesterday, 'ip'),
                todayUv: stat.column(data.today, 'uv'),
                yesterdayUv: stat.column(data.yesterday, 'uv')
            });
        });
    }

    function loadLog() {
        stat.get(url + '/log', { page: logPage }, showLog);
    }

    function loadDetail() {
        stat.get(url + '/detail', { tab: tab, range: range }, function (sections) {
            detail.innerHTML = '';
            sections.forEach(function (data) {
                detail.appendChild(section(data));
            });
        });
    }

    function loadAll() {
        loadHours();
        loadTrend();
        loadCompare();
        loadLog();
        loadDetail();
    }

    page.querySelector('[data-role=query]').addEventListener('click', loadHours);
    page.querySelector('[data-role=refresh]').addEventListener('click', loadAll);
    loadAll();
});
