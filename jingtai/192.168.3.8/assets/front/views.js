/*
 * 浏览量：页面上带 data-views-url 的地方，打开页面后去访问一次这个地址，
 * 给这条内容的浏览量加 1，并把拿回来的最新数字显示在这个地方。
 * 内容页模板里用 <@extra.views content=content /> 就会输出这样一个地方并引入本文件。
 * 本文件是程序的一部分，程序会把它放进每个站点静态文件夹的 assets/front 里；在那里改了也会被程序换回来。
 */
(function () {
    document.querySelectorAll('[data-views-url]').forEach(function (element) {
        fetch(element.dataset.viewsUrl, { method: 'POST' })
            .then(function (response) {
                return response.ok ? response.json() : null;
            })
            .then(function (result) {
                if (result && typeof result.views === 'number') {
                    element.textContent = result.views;
                }
            })
            .catch(function () {
                /* 计数失败不影响看内容，页面上保持原来的数字 */
            });
    });
})();
