/*
 * 新建栏目表单里的选模板：随着选的栏目类型，只留下这个栏目能用的模板。
 * 单页栏目的列表位置放单页模板、没有内容模板；内容模板只列同类型的。修改栏目时类型不能换，程序已经挑好了，这里不动。
 * 整页打开的表单在加载时自己调一次；栏目列表的弹层里打开的，列表页把表单放进弹层以后再调。
 */
window.cmsCategoryForm = function (root) {
    var type = root.querySelector('#typeCode');
    var list = root.querySelector('#listTemplate');
    var detail = root.querySelector('#detailTemplate');
    var label = root.querySelector('[data-role="list-template-label"]');
    if (!type || !list) {
        return;
    }
    // 只留下 keep 认可的选项；选着的被藏起来了就改回"单独建一套"
    function filter(select, keep) {
        Array.prototype.forEach.call(select.options, function (option) {
            if (!option.value) {
                return;
            }
            var show = keep(option);
            option.hidden = !show;
            option.disabled = !show;
            if (!show && option.selected) {
                select.value = '';
            }
        });
    }
    function refresh() {
        var chosen = type.options[type.selectedIndex];
        var single = chosen && chosen.getAttribute('data-single') === '1';
        filter(list, function (option) {
            return option.getAttribute('data-kind') === (single ? 'page' : 'list');
        });
        if (label) {
            label.textContent = single ? '单页模板' : '列表模板';
        }
        if (detail) {
            detail.closest('.form-row').hidden = single;
            filter(detail, function (option) {
                return option.getAttribute('data-type') === type.value;
            });
        }
    }
    type.addEventListener('change', refresh);
    refresh();
};
window.cmsCategoryForm(document);
