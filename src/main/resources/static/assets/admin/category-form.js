/*
 * 栏目表单：交给 Layui 画下拉框、勾选框、折叠面板；新建栏目时随着选的栏目类型，只留下这个栏目能用的模板。
 * 单页栏目的列表位置放单页模板、没有内容模板；内容模板只列同类型的。专题栏目多一行"调用栏目"，没有上级栏目。修改栏目时类型不能换，程序已经挑好了，这里不动。
 * 整页打开的表单在加载时自己调一次；栏目列表的弹层里打开的，列表页把表单放进弹层以后再调 cmsCategoryForm(弹层)。
 * Layui 的下拉框不认 option 的 hidden，所以筛选是把能用的选项重新放一遍，原来的全部选项记在下拉框的 allOptions 上。
 */
layui.use(['form', 'element'], function () {
    var form = layui.form;
    var element = layui.element;

    // 只留下 keep 认可的选项（"单独建一套"那个空值的一直留着）；原来选着的被筛掉了就改回"单独建一套"
    function filter(select, keep) {
        if (!select.allOptions) {
            select.allOptions = Array.prototype.map.call(select.options, function (option) {
                return option.cloneNode(true);
            });
        }
        var chosen = select.value;
        select.textContent = '';
        select.allOptions.forEach(function (option) {
            if (!option.value || keep(option)) {
                select.appendChild(option.cloneNode(true));
            }
        });
        select.value = chosen;
        if (select.value !== chosen) {
            select.value = '';
        }
    }

    function refresh(root) {
        var type = root.querySelector('#typeCode');
        var list = root.querySelector('#listTemplate');
        var detail = root.querySelector('#detailTemplate');
        var label = root.querySelector('[data-role="list-template-label"]');
        if (!type || !list) {
            return;
        }
        var chosen = type.options[type.selectedIndex];
        var single = chosen && chosen.getAttribute('data-single') === '1';
        // 专题栏目才要选调用栏目；专题栏目只能是大栏目，上级栏目那一行收起来
        var special = chosen && chosen.getAttribute('data-special') === '1';
        var sourceRow = root.querySelector('[data-role="source-row"]');
        var parent = root.querySelector('#parentId');
        if (sourceRow) {
            sourceRow.hidden = !special;
        }
        if (parent) {
            parent.closest('.form-row').hidden = special;
            if (special) {
                parent.value = '0';
            }
        }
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
        form.render('select');
    }

    // 选了别的栏目类型：在这个下拉框所在的表单里重新筛模板
    form.on('select(categoryType)', function (data) {
        refresh(data.elem.closest('form'));
    });

    window.cmsCategoryForm = function (root) {
        refresh(root);
        form.render();
        element.render('collapse');
    };
    window.cmsCategoryForm(document);
});
