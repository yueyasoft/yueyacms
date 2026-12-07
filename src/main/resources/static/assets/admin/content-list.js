/*
 * 内容列表上的勾选和批量操作：
 * 表头的勾选框一点，本页的内容全选或全不选；
 * 点批量操作的按钮时，一条都没勾就提醒先勾选；删除、彻底删除、移动还要再问一句。
 */
(function () {
    var checkAll = document.querySelector('[data-role="check-all"]');
    var batchForm = document.querySelector('#batchForm');
    if (!checkAll || !batchForm) {
        return;
    }

    function boxes() {
        return Array.prototype.slice.call(document.querySelectorAll('input[name="ids"]'));
    }

    function checkedCount() {
        return boxes().filter(function (box) {
            return box.checked;
        }).length;
    }

    checkAll.addEventListener('change', function () {
        boxes().forEach(function (box) {
            box.checked = checkAll.checked;
        });
    });

    /* 有一条没勾，表头的勾选框就不算全选 */
    boxes().forEach(function (box) {
        box.addEventListener('change', function () {
            checkAll.checked = boxes().length > 0 && checkedCount() === boxes().length;
        });
    });

    batchForm.addEventListener('submit', function (event) {
        var button = event.submitter;
        var count = checkedCount();
        if (count === 0) {
            event.preventDefault();
            alert('请先在列表左边勾选内容');
            return;
        }
        var question = button && button.dataset.confirm;
        if (question && !confirm(question.replace('{count}', count))) {
            event.preventDefault();
        }
    });
})();
