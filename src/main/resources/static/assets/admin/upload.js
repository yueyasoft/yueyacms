/*
 * 上传。全后台只有这里的两个上传函数：
 * cmsUploadImage(文件) 传图片，缩略图、正文插图、图片类的填写项目都调用它；
 * cmsUploadFile(文件) 传附件（供人下载的文件），大文件也行：用 tus 断点续传（tus.min.js），断了会自己接着传。
 * 成功都得到 { path, url }（附件还有 name），失败抛出带中文原因的错误。
 * 第二个参数可以不传：传了的话，上传过程中会不断用已传的百分比（0 到 100 的整数）调它，用来显示进度。
 * 上传接口的地址写在引入本文件的 script 标签上：data-upload-url（图片）、data-file-url（附件）、
 * data-file-finish-url（附件传完以后收下）。传附件的页面要在本文件前面引入 tus.min.js。
 */
(function () {
    var imageUrl = document.currentScript.dataset.uploadUrl;
    var fileUrl = document.currentScript.dataset.fileUrl;
    var fileFinishUrl = document.currentScript.dataset.fileFinishUrl;
    var IMAGE_MAX_BYTES = 5 * 1024 * 1024;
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

    /* 服务器不收时给的原因。新建上传被拒时是 {"message": 原因}；文件太大是 413 */
    function tusErrorMessage(error) {
        var response = error.originalResponse;
        if (!response) {
            return NETWORK_ERROR;
        }
        if (response.getStatus() === 413) {
            return '文件太大，超过了能上传的大小';
        }
        try {
            return JSON.parse(response.getBody()).message || NETWORK_ERROR;
        } catch (e) {
            return NETWORK_ERROR;
        }
    }

    /* 传完以后让服务器收下：放进站点的 upload 文件夹并登记 */
    async function finishFile(uploadUrl) {
        var form = new FormData();
        form.append('upload', uploadUrl);
        var response;
        var result;
        try {
            response = await fetch(fileFinishUrl, { method: 'POST', body: new URLSearchParams(form) });
            result = await response.json();
        } catch (e) {
            throw new Error(NETWORK_ERROR);
        }
        if (!response.ok || !result.url) {
            throw new Error(result.message || '上传失败，请重试');
        }
        return result;
    }

    /* 附件能传哪些格式、最大多大由服务器说了算 */
    window.cmsUploadFile = function (file, onProgress) {
        return new Promise(function (resolve, reject) {
            var upload = new tus.Upload(file, {
                endpoint: fileUrl,
                retryDelays: [0, 1000, 3000, 5000, 10000],
                metadata: { filename: file.name, filetype: file.type },
                removeFingerprintOnSuccess: true,
                onProgress: function (sent, total) {
                    if (onProgress && total > 0) {
                        onProgress(Math.floor(sent * 100 / total));
                    }
                },
                onError: function (error) {
                    reject(new Error(tusErrorMessage(error)));
                },
                onSuccess: function () {
                    finishFile(upload.url).then(resolve, reject);
                }
            });
            /* 上次没传完的同一个文件，接着传 */
            upload.findPreviousUploads().then(function (previous) {
                if (previous.length > 0) {
                    upload.resumeFromPreviousUpload(previous[0]);
                }
                upload.start();
            });
        });
    };
})();
