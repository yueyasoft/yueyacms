/*
 * 左侧菜单：点一级菜单展开下级，再点一下收起。
 * 展开、收起记在浏览器里，刷新、换一页都保持原样；没记过的一律收起。
 * 登录页打开时把这些记录清掉（见 login.ftlh），所以每次登录进来全部是收起的。
 * 当前页面所在的那一块不会自动展开，收着的时候名字变亮，提示"你在这里面"（样式在 shell.css）。
 */
(function () {
    var KEY_PREFIX = 'cms.menu.';
    var sidebar = document.querySelector('.sidebar');
    sidebar.querySelectorAll('[data-menu]').forEach(function (box) {
        var key = KEY_PREFIX + box.getAttribute('data-menu');
        box.classList.toggle('open', localStorage.getItem(key) === '1');
        box.querySelector(':scope > [data-menu-toggle]').addEventListener('click', function () {
            var open = box.classList.toggle('open');
            localStorage.setItem(key, open ? '1' : '0');
        });
    });
    // 打开页面时照记录摆好的样子不要动画，免得每换一页箭头都转一下；摆好以后点的时候才有动画
    requestAnimationFrame(function () {
        sidebar.classList.add('menu-ready');
    });
})();
