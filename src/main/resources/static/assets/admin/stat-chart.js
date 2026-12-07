/*
 * 统计概况上的走势图：照 data-points（每天一个点）和 data-series（画哪几条线）画折线图。
 * 一条纵轴从 0 开始，几条淡淡的横线；上面是图例，线的末端写上名字和最后一天的数（两条挨得太近时不写，看图例）；
 * 鼠标移上去有一条竖线跟着，旁边的小框里列出那一天每条线的数。每天的数字在图下面的表里也能看到。
 * 线的颜色在 stat.css 里（--stat-pv、--stat-uv），文字都用正文的颜色。
 */
(function () {
    var NS = 'http://www.w3.org/2000/svg';
    var HEIGHT = 260;
    var PAD = { top: 12, right: 96, bottom: 28, left: 52 };

    /** stat.css 里定的颜色（--stat-xxx）。图上的线和字是 SVG 属性，属性里不能直接写 var()，先取出来 */
    function color(name) {
        return getComputedStyle(document.documentElement).getPropertyValue('--stat-' + name).trim();
    }

    function el(name, attrs, parent) {
        var node = document.createElementNS(NS, name);
        Object.keys(attrs).forEach(function (key) {
            node.setAttribute(key, attrs[key]);
        });
        if (parent) {
            parent.appendChild(node);
        }
        return node;
    }

    function text(parent, x, y, value, attrs) {
        var node = el('text', Object.assign({ x: x, y: y, 'font-size': 12, fill: color('ink-2') }, attrs || {}), parent);
        node.textContent = value;
        return node;
    }

    /** 纵轴的刻度：0 到一个整齐的数，分 4 格 */
    function niceMax(max) {
        if (max <= 4) {
            return 4;
        }
        var step = max / 4;
        var power = Math.pow(10, Math.floor(Math.log10(step)));
        var nice = [1, 2, 2.5, 5, 10].map(function (n) { return n * power; }).find(function (n) { return n >= step; });
        return nice * 4;
    }

    function draw(box) {
        var points = JSON.parse(box.getAttribute('data-points'));
        var series = JSON.parse(box.getAttribute('data-series'));
        box.textContent = '';
        if (!points.length) {
            return;
        }
        // 图例
        var legend = document.createElement('div');
        legend.className = 'stat-legend';
        series.forEach(function (s) {
            var item = document.createElement('span');
            item.className = 'stat-legend-item';
            var key = document.createElement('span');
            key.className = 'stat-key';
            key.style.background = 'var(--stat-' + s.key + ')';
            item.appendChild(key);
            item.appendChild(document.createTextNode(s.name));
            legend.appendChild(item);
        });
        box.appendChild(legend);

        var width = box.clientWidth;
        var plotW = width - PAD.left - PAD.right;
        var plotH = HEIGHT - PAD.top - PAD.bottom;
        var max = niceMax(Math.max.apply(null, points.map(function (p) {
            return Math.max.apply(null, series.map(function (s) { return p[s.key]; }));
        })));
        var x = function (i) { return PAD.left + (points.length === 1 ? plotW / 2 : i * plotW / (points.length - 1)); };
        var y = function (v) { return PAD.top + plotH - v / max * plotH; };
        var svg = el('svg', { viewBox: '0 0 ' + width + ' ' + HEIGHT, height: HEIGHT, role: 'img',
            'aria-label': '最近 ' + points.length + ' 天的' + series.map(function (s) { return s.name; }).join('和') }, box);

        // 横线和纵轴的数
        for (var t = 0; t <= 4; t++) {
            var value = max / 4 * t;
            var ty = y(value);
            el('line', { x1: PAD.left, x2: PAD.left + plotW, y1: ty, y2: ty,
                stroke: t === 0 ? color('axis') : color('grid'), 'stroke-width': 1 }, svg);
            text(svg, PAD.left - 8, ty + 4, String(Math.round(value)), { 'text-anchor': 'end' });
        }
        // 横轴的日子，大约 6 个
        var every = Math.max(1, Math.ceil(points.length / 6));
        points.forEach(function (p, i) {
            if (i % every === 0 || i === points.length - 1) {
                text(svg, x(i), HEIGHT - 8, p.d, { 'text-anchor': 'middle' });
            }
        });
        // 每条线
        series.forEach(function (s) {
            el('polyline', { points: points.map(function (p, i) { return x(i) + ',' + y(p[s.key]); }).join(' '),
                fill: 'none', stroke: color(s.key), 'stroke-width': 2,
                'stroke-linejoin': 'round', 'stroke-linecap': 'round' }, svg);
        });
        // 线的末端写名字和最后一天的数；两条挨得太近就都不写，看图例
        var last = points[points.length - 1];
        var ends = series.map(function (s) { return y(last[s.key]); });
        var crowded = ends.some(function (a, i) {
            return ends.some(function (b, j) { return i !== j && Math.abs(a - b) < 16; });
        });
        if (!crowded) {
            series.forEach(function (s, i) {
                text(svg, PAD.left + plotW + 8, ends[i] + 4, s.name + ' ' + last[s.key], { fill: color('ink') });
            });
        }

        // 鼠标移上去：一条竖线跟着，几个点标出来，旁边的小框写数
        var cross = el('line', { y1: PAD.top, y2: PAD.top + plotH, stroke: color('axis'), 'stroke-width': 1,
            visibility: 'hidden' }, svg);
        var dots = series.map(function (s) {
            return el('circle', { r: 4.5, fill: color(s.key), stroke: '#fff', 'stroke-width': 2,
                visibility: 'hidden' }, svg);
        });
        var tip = document.createElement('div');
        tip.className = 'stat-tip';
        tip.hidden = true;
        box.appendChild(tip);
        var hit = el('rect', { x: PAD.left - 10, y: PAD.top, width: plotW + 20, height: plotH, fill: 'transparent' }, svg);

        function show(i) {
            var p = points[i];
            cross.setAttribute('x1', x(i));
            cross.setAttribute('x2', x(i));
            cross.setAttribute('visibility', 'visible');
            series.forEach(function (s, k) {
                dots[k].setAttribute('cx', x(i));
                dots[k].setAttribute('cy', y(p[s.key]));
                dots[k].setAttribute('visibility', 'visible');
            });
            tip.textContent = '';
            var day = document.createElement('div');
            day.className = 'stat-tip-day';
            day.textContent = p.d;
            tip.appendChild(day);
            series.forEach(function (s) {
                var row = document.createElement('div');
                row.className = 'stat-tip-row';
                var key = document.createElement('span');
                key.className = 'stat-key';
                key.style.background = 'var(--stat-' + s.key + ')';
                var value = document.createElement('b');
                value.textContent = p[s.key];
                row.appendChild(key);
                row.appendChild(value);
                row.appendChild(document.createTextNode(s.name));
                tip.appendChild(row);
            });
            tip.hidden = false;
            var scale = svg.getBoundingClientRect().width / width;
            var left = x(i) * scale + 14;
            if (left + tip.offsetWidth > box.clientWidth) {
                left = x(i) * scale - tip.offsetWidth - 14;
            }
            tip.style.left = left + 'px';
            tip.style.top = (legend.offsetHeight + PAD.top) + 'px';
        }

        function hide() {
            cross.setAttribute('visibility', 'hidden');
            dots.forEach(function (d) { d.setAttribute('visibility', 'hidden'); });
            tip.hidden = true;
        }

        hit.addEventListener('pointermove', function (event) {
            var rect = svg.getBoundingClientRect();
            var px = (event.clientX - rect.left) * width / rect.width;
            var i = points.length === 1 ? 0 : Math.round((px - PAD.left) / plotW * (points.length - 1));
            show(Math.max(0, Math.min(points.length - 1, i)));
        });
        hit.addEventListener('pointerleave', hide);
    }

    var boxes = document.querySelectorAll('.stat-chart');
    boxes.forEach(draw);
    var timer;
    window.addEventListener('resize', function () {
        clearTimeout(timer);
        timer = setTimeout(function () { boxes.forEach(draw); }, 150);
    });
})();
