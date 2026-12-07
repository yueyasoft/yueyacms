/*
 * 上传。全后台只有这里的两个上传函数：
 * cmsUploadImage(文件) 传图片，缩略图、正文插图、图片类的填写项目都调用它；
 * cmsUploadFile(文件) 传附件（供人下载的文件）。
 * 成功都得到 { path, url }（附件还有 name），失败抛出带中文原因的错误。
 * 第二个参数可以不传：传了的话，上传过程中会不断用已传的百分比（0 到 100 的整数）调它，用来显示进度。
 * 两个上传接口的地址写在引入本文件的 script 标签上：data-upload-url（图片）、data-file-url（附件）。
 */
(function () {
    var imageUrl = document.currentScript.dataset.uploadUrl;
    var fileUrl = document.currentScript.dataset.fileUrl;
    var IMAGE_MAX_BYTES = 5 * 1024 * 1024;
    var FILE_MAX_BYTES = 100 * 1024 * 1024;
    var IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'];
    var NETWORK_ERROR = '上传失败，请检查网络或重新登录后再试';

    /* 用 XMLHttpRequest 传：它能报上传进度（fetch 不能） */
    function upload(url, file, onProgress) {
        return new Promise(function (resolve, reject) {
            var request = new XMLHttpRequest();
            request.open('POST', url);
            if (onProgress) {
                request.upload.addEventListener('progress', function (event) {
                    if (event.lengthComputable) {
                        onProgress(Math.round(event.loaded * 100 / event.total));
                    }
                });
            }
            request.addEventListener('load', function () {
                var result;
                try {
                    result = JSON.parse(request.responseText);
                } catch (e) {
                    /* 回来的不是程序的答复（比如登录过期被带到了登录页） */
                    reject(new Error(NETWORK_ERROR));
                    return;
                }
                if (request.status < 200 || request.status >= 300 || !result.url) {
                    reject(new Error(result.message || '上传失败，请重试'));
                    return;
                }
                resolve(result);
            });
            request.addEventListener('error', function () {
                reject(new Error(NETWORK_ERROR));
            });
            var form = new FormData();
            form.append('file', file);
            request.send(form);
        });
    }

    window.cmsUploadImage = async function (file, onProgress) {
        if (IMAGE_TYPES.indexOf(file.type) < 0) {
            throw new Error('只能上传 jpg、png、gif、webp 格式的图片');
        }
        if (file.size > IMAGE_MAX_BYTES) {
            throw new Error('图片不能超过 5MB');
        }
        return upload(imageUrl, file, onProgress);
    };

    /* 附件能传哪些格式由服务器说了算，这里只先拦一下太大的 */
    window.cmsUploadFile = async function (file, onProgress) {
        if (file.size > FILE_MAX_BYTES) {
            throw new Error('文件不能超过 100MB');
        }
        return upload(fileUrl, file, onProgress);
    };
})();
