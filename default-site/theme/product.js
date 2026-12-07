/*
 * 产品详情页的图集：点（或鼠标移到）下面的小图，上面的大图换成它。
 * 结构见 detail_product_chanpin.ftlh：[data-gallery] 里有大图 [data-role="main"] 和一排 .pd-thumb（data-src 是大图地址）。
 * 脚本没跑起来时，大图就是第一张，照样能看。
 */
(function () {
    document.querySelectorAll('[data-gallery]').forEach(function (gallery) {
        var main = gallery.querySelector('[data-role="main"]');
        var thumbs = gallery.querySelectorAll('.pd-thumb');
        if (!main) {
            return;
        }
        thumbs.forEach(function (thumb) {
            function show() {
                main.src = thumb.getAttribute('data-src');
                thumbs.forEach(function (other) {
                    other.classList.toggle('active', other === thumb);
                });
            }
            thumb.addEventListener('click', show);
            thumb.addEventListener('mouseenter', show);
        });
    });
})();
