/*
 * 访问统计：页面打开以后报一次"有人看了这一页"，能跑这段脚本的就是真实访客（蜘蛛、采集程序一般不跑脚本）。
 * 报回去的是：看的哪一页、从哪里点过来的、页面标题、屏幕大小、访客编号、是不是第一次来。
 * 访客编号是第一次来时在浏览器里存的一个随机号，只用来算有几个人，认不出是谁。
 * 程序生成页面时自动在每一页最后加上这段脚本，不用在模板里写。
 * 本文件是程序的一部分，程序会把它放进每个站点静态文件夹的 assets/front 里；在那里改了也会被程序换回来。
 */
(function () {
    var script = document.currentScript;
    var url = script && script.getAttribute('data-url');
    if (!url) {
        return;
    }
    var key = 'cms_visitor';
    var id = null;
    var isNew = '0';
    try {
        id = localStorage.getItem(key);
    } catch (e) {
        /* 浏览器不让存的时候，每次都当新访客 */
    }
    if (!/^[0-9a-f]{32}$/.test(id || '')) {
        var bytes = new Uint8Array(16);
        (window.crypto || window.msCrypto).getRandomValues(bytes);
        id = '';
        for (var i = 0; i < bytes.length; i++) {
            id += ('0' + bytes[i].toString(16)).slice(-2);
        }
        isNew = '1';
        try {
            localStorage.setItem(key, id);
        } catch (e) {
            /* 存不下也照样报这一次 */
        }
    }
    var data = new URLSearchParams();
    data.append('u', location.pathname + location.search);
    data.append('r', document.referrer || '');
    data.append('t', document.title || '');
    data.append('s', screen.width + 'x' + screen.height);
    data.append('v', id);
    data.append('n', isNew);
    if (navigator.sendBeacon) {
        navigator.sendBeacon(url, data);
    } else if (window.fetch) {
        fetch(url, { method: 'POST', body: data, keepalive: true });
    }
})();
