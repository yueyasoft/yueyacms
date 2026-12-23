/*
 * 后台每一页都用的交互，弹框统一用 Layui 的弹层（layer），不用浏览器自带的 alert、confirm、prompt：
 * 1. 操作结果：页面上 data-flash="success" 的提示用一闪而过的小提示显示，data-flash="error" 的用要点"确定"的提示框显示。
 * 2. 提交前先问一句：表单上写 data-confirm="要问的话"，或者写在点的那个提交按钮上（按钮上的优先）。
 *    话里的 {count} 换成这个表单里勾了几条（勾选框的名字是 ids，也算上用 form 属性归到这个表单的）。
 *    表单上再写 data-cancel-reset，点了取消就把表单清空（比如选了文件就提交的导入）。
 * 3. 必须先勾选：表单上写 data-need-checked，一条都没勾就提醒，不提交。
 * 4. 提交前先填一个值：表单上写 data-prompt="弹层标题" 和 data-prompt-field="填到哪个输入框的名字"，
 *    再写 data-prompt-value="原来的值" 的话弹层里先填着它（改名用）。
 *    要填好几项的：按钮上写 data-dialog，在弹层里显示一个表单（见下面 data-dialog 那一段）。
 * 5. 界面组件：带 layui-form 的地方由 Layui 画下拉框、勾选框、单选框、开关；layui-collapse 是折叠面板；
 *    带 data-datetime 的输入框点了弹出日期时间选择器（填出来是 2026-01-31 08:30）；
 *    浏览器自带的选文件框（type="file" 带 layui-input）换成"选择文件"按钮，旁边显示选中的文件名。
 * 6. 顶部"当前站点"下拉框（lay-filter="topbarSite"）：选了别的站点就跳到那个站点的后台。
 *    右上角点名字（#userMenu）弹出 Layui 下拉菜单，里面是"修改密码"。面包屑（layui-breadcrumb）由 Layui 加分隔线。
 * 7. 全选：表头的勾选框写 lay-filter="checkAll"，一点就把页面上 name="ids" 的勾选框全勾上或全取消；
 *    每一行的写 lay-filter="checkRow"，有一条没勾，表头的就不算全选。
 * 8. 悬停提示：写了 data-tips="要显示的字" 的地方，鼠标移上去马上弹出 Layui 的提示，移开就收起；字是空的不弹。
 *    要显示的字可能是访客带来的（网址、来路），放进提示前先转义，当成普通文字显示。
 * 9. 页面往下滚了以后，右下角出现 Layui 的"回到顶部"按钮。
 */
layui.use(['layer', 'form', 'element', 'laydate', 'dropdown', 'util'], function () {
    var layer = layui.layer;
    var form = layui.form;

    form.render();
    layui.element.render('collapse');
    layui.element.render('breadcrumb');
    layui.util.fixbar();

    /* 点按钮后在弹层里填：按钮上写 data-dialog="页面上某个 <template> 的 id"、data-dialog-title="弹层标题"，
       template 里放一个表单。点"确定"提交这个表单，必填的没填由浏览器提醒 */
    document.querySelectorAll('[data-dialog]').forEach(function (button) {
        button.addEventListener('click', function () {
            layer.open({
                type: 1,
                title: button.getAttribute('data-dialog-title'),
                area: '420px',
                content: document.getElementById(button.getAttribute('data-dialog')).innerHTML,
                btn: ['确定', '取消'],
                success: function (layero) {
                    // 弹层里的下拉框展开时要能伸到弹层外面
                    layero.find('.layui-layer-content').css('overflow', 'visible');
                    form.render();
                },
                yes: function (index, layero) {
                    var dialogForm = layero[0].querySelector('form');
                    if (dialogForm.reportValidity()) {
                        dialogForm.submit();
                    }
                }
            });
        });
    });

    /* 在整个页面上听鼠标移到了哪里，所以页面打开以后才放进来的内容（统计页的表格）也有提示 */
    var tipIndex = null;
    var tipElement = null;
    document.addEventListener('mouseover', function (event) {
        var element = event.target.closest('[data-tips]');
        if (element === tipElement) {
            return;
        }
        if (tipIndex !== null) {
            layer.close(tipIndex);
            tipIndex = null;
        }
        tipElement = element;
        var text = element ? element.getAttribute('data-tips') : '';
        if (text) {
            tipIndex = layer.tips(layui.util.escape(text).replace(/\n/g, '<br>'), element,
                { tips: 1, time: 0, maxWidth: 420 });
        }
    });

    var userMenu = document.getElementById('userMenu');
    if (userMenu) {
        layui.dropdown.render({
            elem: userMenu,
            data: [{ title: '修改密码', href: userMenu.getAttribute('data-password-url') }]
        });
    }

    document.querySelectorAll('input[data-datetime]').forEach(function (input) {
        layui.laydate.render({ elem: input, type: 'datetime', format: 'yyyy-MM-dd HH:mm' });
    });

    document.querySelectorAll('input[type="file"].layui-input').forEach(function (input) {
        var box = document.createElement('div');
        box.className = 'file-choose';
        var button = document.createElement('button');
        button.type = 'button';
        button.className = 'layui-btn layui-btn-primary';
        button.innerHTML = '<i class="layui-icon layui-icon-upload"></i> 选择文件';
        var name = document.createElement('span');
        name.className = 'file-choose-name';
        name.textContent = '未选择文件';
        input.parentNode.insertBefore(box, input);
        input.classList.remove('layui-input');
        input.classList.add('visually-hidden');
        box.appendChild(input);
        box.appendChild(button);
        box.appendChild(name);
        button.addEventListener('click', function () {
            input.click();
        });
        input.addEventListener('change', function () {
            name.textContent = input.files.length ? input.files[0].name : '未选择文件';
        });
    });

    form.on('select(topbarSite)', function (data) {
        if (data.value && data.value !== 'current') {
            location.href = data.value;
        }
    });

    function rowBoxes() {
        return Array.prototype.slice.call(document.querySelectorAll('input[type="checkbox"][name="ids"]'));
    }

    /* 勾选框由 Layui 画，改了勾选状态要让它重画一下。
       勾了几条变了以后在页面上发一个 cms:checked-change 事件，要跟着变的地方自己听（比如内容列表的批量按钮） */
    function checkedChanged() {
        document.dispatchEvent(new CustomEvent('cms:checked-change'));
    }

    form.on('checkbox(checkAll)', function (data) {
        rowBoxes().forEach(function (box) {
            box.checked = data.elem.checked;
        });
        form.render('checkbox');
        checkedChanged();
    });

    form.on('checkbox(checkRow)', function () {
        var all = document.querySelector('input[lay-filter="checkAll"]');
        var boxes = rowBoxes();
        if (all) {
            all.checked = boxes.length > 0 && boxes.every(function (box) {
                return box.checked;
            });
            form.render('checkbox');
        }
        checkedChanged();
    });

    document.querySelectorAll('[data-flash]').forEach(function (box) {
        var text = box.textContent.trim();
        box.hidden = true;
        if (box.getAttribute('data-flash') === 'error') {
            layer.alert(text, { icon: 2, title: '提示' });
        } else {
            layer.msg(text, { icon: 1 });
        }
    });

    function checkedCount(form) {
        return Array.prototype.filter.call(form.elements, function (element) {
            return element.name === 'ids' && element.type === 'checkbox' && element.checked;
        }).length;
    }

    /* 问过了、用户点了确定，再真正提交一次。带上当初点的那个按钮，按钮的名字和值才会一起交上去 */
    function submitAgain(form, submitter) {
        form.setAttribute('data-confirmed', '1');
        if (form.requestSubmit) {
            if (submitter) {
                form.requestSubmit(submitter);
            } else {
                form.requestSubmit();
            }
            return;
        }
        if (submitter && submitter.name) {
            var hidden = document.createElement('input');
            hidden.type = 'hidden';
            hidden.name = submitter.name;
            hidden.value = submitter.value;
            form.appendChild(hidden);
        }
        form.submit();
    }

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (event.defaultPrevented) {
            return;
        }
        if (form.getAttribute('data-confirmed') === '1') {
            form.removeAttribute('data-confirmed');
            return;
        }
        var submitter = event.submitter;
        var count = checkedCount(form);
        if (form.hasAttribute('data-need-checked') && count === 0) {
            event.preventDefault();
            layer.msg('请先在列表左边勾选内容', { icon: 0 });
            return;
        }
        var question = (submitter && submitter.getAttribute('data-confirm')) || form.getAttribute('data-confirm');
        var promptTitle = form.getAttribute('data-prompt');
        if (!question && !promptTitle) {
            return;
        }
        event.preventDefault();

        if (promptTitle) {
            var promptValue = form.getAttribute('data-prompt-value') || '';
            layer.prompt({ title: promptTitle, formType: 0, value: promptValue }, function (value, index) {
                if (!value.trim()) {
                    layer.msg('请填写', { icon: 0 });
                    return;
                }
                form.elements[form.getAttribute('data-prompt-field')].value = value.trim();
                layer.close(index);
                submitAgain(form, submitter);
            });
            return;
        }

        var confirmed = false;
        layer.confirm(question.replace('{count}', count), {
            icon: 3,
            title: '确认',
            end: function () {
                if (!confirmed && form.hasAttribute('data-cancel-reset')) {
                    form.reset();
                }
            }
        }, function (index) {
            confirmed = true;
            layer.close(index);
            submitAgain(form, submitter);
        });
    });
});
