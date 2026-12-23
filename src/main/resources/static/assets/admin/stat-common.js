/*
 * 统计两页（真实访客、爬虫）共用的几样东西，放在 window.cmsStat 里：
 * get 向后台要数据；chart 用 ECharts 画图，column 给它备数；switcher 管一排切换按钮；cell、pair、row 拼表格的行；
 * pager 画翻页条（和后台别的列表的翻页条 admin/pager.ftlh 一个样子，只是点了不换页面，再要一次数）。
 * 要数据出错时把原因弹出来。
 */
(function () {
    /** stat.css 里定的颜色（--stat-xxx） */
    function color(name) {
        return getComputedStyle(document.documentElement).getPropertyValue('--stat-' + name).trim();
    }

    /** 向后台要数据：url 加上 params 里的条件，拿到以后交给 done */
    function get(url, params, done) {
        var query = Object.keys(params).map(function (key) {
            return encodeURIComponent(key) + '=' + encodeURIComponent(params[key]);
        }).join('&');
        fetch(url + '?' + query, { headers: { 'Accept': 'application/json' }, credentials: 'same-origin' })
            .then(function (response) {
                if (response.ok) {
                    return response.json();
                }
                // 条件不对时后台回的是 { message }；别的错（没权限、程序出错）回的是网页，只报状态码
                return response.text().then(function (text) {
                    var message = '';
                    try {
                        message = JSON.parse(text).message;
                    } catch (ignored) {
                        message = '';
                    }
                    throw new Error(message || ('出错了，状态码 ' + response.status));
                });
            })
            .then(done)
            .catch(function (error) {
                layui.layer.alert(error.message, { icon: 2, title: '提示' });
            });
    }

    /**
     * 图表（ECharts）。box 是放图的地方；series 是图上有哪几组数：
     * [{ key: 数据里的哪一组, name: 名字, bar: 画成柱子（不写是折线）, dashed: 虚线, off: 一开始不显示（点图例打开）, area: 线下面涂色 }]。
     * 返回一个函数：把横轴上的字（labels）和各组数（columns，key → 一组数）交给它就画出来
     */
    function chart(box, series) {
        var instance = echarts.init(box);
        var selected = {};
        series.forEach(function (item) {
            selected[item.name] = !item.off;
        });
        var hasBar = series.some(function (item) {
            return item.bar;
        });
        window.addEventListener('resize', function () {
            instance.resize();
        });
        return function (labels, columns) {
            instance.setOption({
                tooltip: { trigger: 'axis' },
                legend: { show: series.length > 1, top: 0, selected: selected },
                grid: { top: series.length > 1 ? 40 : 16, left: 8, right: 16, bottom: 8, containLabel: true },
                xAxis: {
                    type: 'category',
                    boundaryGap: hasBar,
                    data: labels,
                    axisLine: { lineStyle: { color: color('axis') } },
                    axisTick: { show: false },
                    axisLabel: { color: color('ink-2') }
                },
                yAxis: {
                    type: 'value',
                    minInterval: 1,
                    axisLabel: { color: color('ink-2') },
                    splitLine: { lineStyle: { color: color('grid') } }
                },
                series: series.map(function (item) {
                    return {
                        name: item.name,
                        type: item.bar ? 'bar' : 'line',
                        smooth: true,
                        showSymbol: false,
                        lineStyle: { width: 2, type: item.dashed ? 'dashed' : 'solid' },
                        areaStyle: item.area ? { opacity: 0.08 } : null,
                        data: columns[item.key]
                    };
                })
            });
        };
    }

    /** 从一串数据里取出某一项，排成一组数：column(points, 'pv') */
    function column(points, key) {
        return points.map(function (point) {
            return point[key];
        });
    }

    /** 一排切换按钮：点哪个哪个变亮，把它的 data-value 交给 changed。返回现在选中的值 */
    function switcher(group, changed) {
        var buttons = group.querySelectorAll('button');
        buttons.forEach(function (button) {
            button.addEventListener('click', function () {
                buttons.forEach(function (other) {
                    other.classList.toggle('layui-btn-primary', other !== button);
                });
                changed(button.dataset.value);
            });
        });
        var current = group.querySelector('button:not(.layui-btn-primary)');
        return current.dataset.value;
    }

    /** 表格的一格。text 没有就空着；className、tips（鼠标放上去弹出来的字，见 admin.js 的 data-tips）可以不给 */
    function cell(text, className, tips) {
        var td = document.createElement('td');
        td.textContent = text == null ? '' : text;
        if (className) {
            td.className = className;
        }
        if (tips) {
            td.setAttribute('data-tips', tips);
        }
        return td;
    }

    /** 分两行的一格：上面一行 main，下面一行小字 sub。哪一行没有就只有另一行；className、tips 和 cell 的一样 */
    function pair(main, sub, className, tips) {
        var td = cell(main || sub, className, tips);
        if (main && sub) {
            td.appendChild(document.createElement('br'));
            var small = document.createElement('span');
            small.className = 'stat-sub';
            small.textContent = sub;
            td.appendChild(small);
        }
        return td;
    }

    /** 把几格拼成一行 */
    function row(cells) {
        var tr = document.createElement('tr');
        cells.forEach(function (td) {
            tr.appendChild(td);
        });
        return tr;
    }

    /** 表格里没有数据时的那一行 */
    function emptyRow(columns) {
        var td = cell('暂无数据', 'table-empty');
        td.colSpan = columns;
        return row([td]);
    }

    /**
     * 翻页条：共几条、上一页、页码（最多列 5 个，当前页尽量在中间）、下一页。
     * box 是放翻页条的地方；data 里有 page 第几页、pageSize 一页几条、total 一共几条；点了哪一页交给 go
     */
    function pager(box, data, go) {
        var pages = Math.max(1, Math.ceil(data.total / data.pageSize));
        var last = Math.min(Math.max(data.page + 2, 5), pages);
        var first = Math.max(last - 4, 1);

        function item(text, target, className) {
            var element = document.createElement(target ? 'a' : 'span');
            element.textContent = text;
            if (className) {
                element.className = className;
            }
            if (target) {
                element.href = 'javascript:;';
                element.addEventListener('click', function () {
                    go(target);
                });
            }
            box.appendChild(element);
        }

        box.innerHTML = '';
        item('共 ' + data.total + ' 条', 0, 'pager-total');
        item('上一页', data.page > 1 ? data.page - 1 : 0, data.page > 1 ? '' : 'disabled');
        for (var number = first; number <= last; number++) {
            item(number, number === data.page ? 0 : number, number === data.page ? 'current' : '');
        }
        item('下一页', data.page < pages ? data.page + 1 : 0, data.page < pages ? '' : 'disabled');
    }

    window.cmsStat = {
        get: get, chart: chart, column: column, switcher: switcher, cell: cell, pair: pair, row: row, emptyRow: emptyRow, pager: pager
    };
})();
