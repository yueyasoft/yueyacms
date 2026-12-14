/*
 * 内容列表上面的批量操作：
 * 1. 一条都没勾时批量按钮是灰的，勾了才能点，左边显示"已选几条"。勾选变了由 admin.js 发 cms:checked-change 事件过来。
 * 2. "更多"是 Layui 的下拉菜单，里面的每一项对应页面上一个不显示的按钮（写着 data-batch-more="菜单里的名字"），
 *    选了哪项就点哪个按钮，所以"要不要再问一句"还是由 admin.js 照按钮上的 data-confirm 统一处理。
 * 3. "移动到"要先选目标栏目：弹出 Layui 弹层，弹层里的内容来自页面上的 <template id="moveTemplate">。
 */
layui.use(['form', 'layer', 'dropdown'], function () {
    var form = layui.form;
    var layer = layui.layer;
    var batchForm = document.getElementById('batchForm');
    if (!batchForm) {
        return;
    }

    function checkedBoxes() {
        return Array.prototype.filter.call(document.querySelectorAll('input[type="checkbox"][name="ids"]'), function (box) {
            return box.checked;
        });
    }

    var buttons = batchForm.querySelectorAll('[data-batch-button]');
    var countBox = document.getElementById('batchCount');

    function refresh() {
        var count = checkedBoxes().length;
        buttons.forEach(function (button) {
            button.disabled = count === 0;
            button.classList.toggle('layui-btn-disabled', count === 0);
        });
        countBox.hidden = count === 0;
        countBox.querySelector('b').textContent = count;
    }

    document.addEventListener('cms:checked-change', refresh);
    refresh();

    var moreButton = document.getElementById('batchMore');
    if (moreButton) {
        var moreItems = Array.prototype.slice.call(batchForm.querySelectorAll('[data-batch-more]'));
        layui.dropdown.render({
            elem: moreButton,
            data: moreItems.map(function (item, index) {
                return { title: item.getAttribute('data-batch-more'), id: index };
            }),
            click: function (data) {
                moreItems[data.id].click();
            }
        });
    }

    var moveButton = document.getElementById('openMoveDialog');
    var moveTemplate = document.getElementById('moveTemplate');
    if (!moveButton || !moveTemplate) {
        return;
    }

    moveButton.addEventListener('click', function () {
        var checked = checkedBoxes();
        if (checked.length === 0) {
            layer.msg('请先勾选内容', { icon: 0 });
            return;
        }
        layer.open({
            type: 1,
            title: '移动到',
            area: '420px',
            content: moveTemplate.innerHTML,
            btn: ['确定', '取消'],
            success: function (layero) {
                var moveForm = layero[0].querySelector('form');
                checked.forEach(function (box) {
                    var input = document.createElement('input');
                    input.type = 'hidden';
                    input.name = 'ids';
                    input.value = box.value;
                    moveForm.appendChild(input);
                });
                form.render('radio');
            },
            yes: function (index, layero) {
                var moveForm = layero[0].querySelector('form');
                if (!moveForm.querySelector('input[name="moveTo"]:checked')) {
                    layer.msg('请选择目标栏目', { icon: 0 });
                    return;
                }
                moveForm.submit();
            }
        });
    });
});
