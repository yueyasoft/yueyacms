/* 标签调用页：给每个代码块的右上角加一个"复制"按钮，点一下把代码复制下来 */
(function () {
    function copyText(text) {
        // 用 http 打开的网站浏览器不给用新的复制接口；新接口被浏览器拒绝时也换老办法
        if (navigator.clipboard && window.isSecureContext) {
            return navigator.clipboard.writeText(text).catch(function () {
                return copyByInput(text);
            });
        }
        return copyByInput(text);
    }

    // 老办法：放进一个看不见的输入框里选中再复制
    function copyByInput(text) {
        return new Promise(function (resolve, reject) {
            var box = document.createElement("textarea");
            box.value = text;
            box.setAttribute("readonly", "");
            box.style.position = "fixed";
            box.style.opacity = "0";
            document.body.appendChild(box);
            box.select();
            var done = document.execCommand("copy");
            document.body.removeChild(box);
            if (done) {
                resolve();
            } else {
                reject();
            }
        });
    }

    document.querySelectorAll("pre.doc-code").forEach(function (code) {
        var box = document.createElement("div");
        box.className = "doc-code-box";
        code.parentNode.insertBefore(box, code);
        box.appendChild(code);

        var button = document.createElement("button");
        button.type = "button";
        button.className = "doc-copy";
        button.textContent = "复制";
        button.addEventListener("click", function () {
            copyText(code.textContent).then(function () {
                button.textContent = "已复制";
            }, function () {
                button.textContent = "复制失败";
            });
            setTimeout(function () {
                button.textContent = "复制";
            }, 1500);
        });
        box.appendChild(button);
    });
})();
