/*
 * 爬虫页：选的日子、选中的爬虫、走势看多少天、日志第几页，四样条件一起向 data-url 要一次数，
 * 拿回来把卡片、走势图、日志都换掉。点卡片、换日子、换天数、翻页、点刷新都是再要一次。
 */
layui.use(['layer', 'laydate'], function () {
    var stat = window.cmsStat;
    var page = document.getElementById('statCrawler');
    var cards = page.querySelector('[data-role=cards]');
    var log = page.querySelector('[data-role=log]');
    var logPager = page.querySelector('[data-role=pager]');
    var draw = stat.chart(page.querySelector('[data-role=chart]'), [
        { key: 'pv', name: '抓取次数', area: true }
    ]);
    var state = { crawler: page.dataset.crawler, date: page.dataset.today, days: 0, page: 1 };

    state.days = stat.switcher(page.querySelector('[data-role=days]'), function (value) {
        state.days = value;
        load();
    });

    layui.laydate.render({
        elem: '#crawlerDate',
        min: page.dataset.earliest,
        max: page.dataset.today,
        value: page.dataset.today,
        btns: ['now', 'confirm'],
        done: function (value) {
            state.date = value;
            state.page = 1;
            load();
        }
    });

    function showCards(data) {
        cards.innerHTML = '';
        data.cards.forEach(function (card) {
            var button = document.createElement('button');
            button.type = 'button';
            button.className = 'crawler-card' + (card.code === data.crawler ? ' crawler-card-on' : '');
            var name = document.createElement('span');
            name.className = 'crawler-card-name';
            name.textContent = card.name;
            var count = document.createElement('span');
            count.className = 'crawler-card-count';
            count.textContent = card.count;
            button.appendChild(name);
            button.appendChild(count);
            button.addEventListener('click', function () {
                state.crawler = card.code;
                state.page = 1;
                load();
            });
            cards.appendChild(button);
        });
    }

    function showLog(data) {
        log.innerHTML = '';
        if (!data.log.length) {
            log.appendChild(stat.emptyRow(7));
        }
        data.log.forEach(function (item) {
            var status = document.createElement('span');
            status.className = item.status >= 400 ? 'layui-badge layui-bg-orange' : 'layui-badge-rim';
            status.textContent = item.status;
            var statusCell = stat.cell('');
            statusCell.appendChild(status);
            var region = [item.region, item.isp].filter(Boolean).join(' ');
            log.appendChild(stat.row([
                stat.cell(item.time, 'stat-nowrap'),
                stat.cell(item.ip, 'stat-nowrap'),
                stat.cell(region),
                stat.cell(item.method + ' ' + item.url, 'stat-url'),
                statusCell,
                stat.cell(item.userAgent, 'stat-ua'),
                stat.cell(item.referer, 'stat-url')
            ]));
        });
        stat.pager(logPager, data, function (number) {
            state.page = number;
            load();
        });
    }

    function load() {
        stat.get(page.dataset.url, state, function (data) {
            page.querySelectorAll('[data-role=name]').forEach(function (element) {
                element.textContent = data.crawlerName;
            });
            showCards(data);
            draw(stat.column(data.trend, 'day'), { pv: stat.column(data.trend, 'pv') });
            showLog(data);
        });
    }

    page.querySelector('[data-role=refresh]').addEventListener('click', load);
    load();
});
