/*
 * 内容列表上的"移动到"：要先选目标栏目，点了弹出 Layui 弹层，弹层里的内容来自页面上的 <template id="moveTemplate">。
 * 全选、批量按钮的"没勾提醒、要不要再问一句"由 admin.js 统一处理
 * （表头勾选框写着 lay-filter="checkAll"，批量表单上写着 data-need-checked，按钮上写着 data-confirm）。
 */
layui.use(['form', 'layer'], function () {
    var form = layui.form;
    var layer = layui.layer;
    var moveButton = document.getElementById('openMoveDialog');
    var moveTemplate = document.getElementById('moveTemplate');
    if (!moveButton || !moveTemplate) {
        return;
    }

    function checkedBoxes() {
        return Array.prototype.filter.call(document.querySelectorAll('input[type="checkbox"][name="ids"]'), function (box) {
            return box.checked;
        });
    }

    moveButton.addEventListener('click', function () {
        var checked = checkedBoxes();
        if (checked.length === 0) {
            layer.msg('请先在列表左边勾选内容', { icon: 0 });
            return;
        }
        layer.open({
            type: 1,
            title: '把勾选的 ' + checked.length + ' 条内容移动到',
            area: '420px',
            content: moveTemplate.innerHTML,
            btn: ['确定移动', '取消'],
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
