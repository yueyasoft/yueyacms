/*
 * 左侧菜单用的是 Layui 的侧边导航：展开、收起、只展开一个（lay-shrink="all"）都是 Layui 自己管，
 * 这里只管一件事：记住现在展开的是哪一个，刷新、换一页以后照样摆回去；没记过的一律收起。
 * 登录页打开时把这条记录清掉（见 login.ftlh），所以每次登录进来全部是收起的。
 */
(function () {
    var KEY = 'cms.menu.open';
    var OPEN_CLASS = 'layui-nav-itemed';
    // 这段脚本紧跟在菜单后面，Layui 还没开始画菜单：先把记着的那个标成展开的
    var opened = localStorage.getItem(KEY);
    document.querySelectorAll('.sidebar [data-menu]').forEach(function (item) {
        item.classList.toggle(OPEN_CLASS, item.getAttribute('data-menu') === opened);
    });
    layui.use('element', function () {
        // 点菜单以后 Layui 先展开或收起，再来这里：点的是一级菜单就把结果记下来
        layui.element.on('nav(adminMenu)', function (link) {
            var item = link.parent();
            if (!item.attr('data-menu')) {
                return;
            }
            if (item.hasClass(OPEN_CLASS)) {
                localStorage.setItem(KEY, item.attr('data-menu'));
            } else {
                localStorage.removeItem(KEY);
            }
        });
    });
})();
