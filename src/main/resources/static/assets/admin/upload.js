/*
 * 上传。全后台只有这里的两个上传函数：
 * cmsUploadImage(文件) 传图片，缩略图、正文插图、图片类的填写项目都调用它；
 * cmsUploadFile(文件) 传附件（供人下载的文件）。
 * 成功都得到 { path, url }（附件还有 name），失败抛出带中文原因的错误。
 * 两个上传接口的地址写在引入本文件的 script 标签上：data-upload-url（图片）、data-file-url（附件）。
 */
(function () {
    var imageUrl = document.currentScript.dataset.uploadUrl;
    var fileUrl = document.currentScript.dataset.fileUrl;
    var IMAGE_MAX_BYTES = 5 * 1024 * 1024;
    var FILE_MAX_BYTES = 100 * 1024 * 1024;
    var IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'];

    async function upload(url, file) {
        var form = new FormData();
        form.append('file', file);
        var response;
        var result;
        try {
            response = await fetch(url, { method: 'POST', body: form, credentials: 'same-origin' });
            result = await response.json();
        } catch (e) {
            throw new Error('上传失败，请检查网络或重新登录后再试');
        }
        if (!response.ok || !result.url) {
            throw new Error(result.message || '上传失败，请重试');
        }
        return result;
    }

    window.cmsUploadImage = async function (file) {
        if (IMAGE_TYPES.indexOf(file.type) < 0) {
            throw new Error('只能上传 jpg、png、gif、webp 格式的图片');
        }
        if (file.size > IMAGE_MAX_BYTES) {
            throw new Error('图片不能超过 5MB');
        }
        return upload(imageUrl, file);
    };

    /* 附件能传哪些格式由服务器说了算，这里只先拦一下太大的 */
    window.cmsUploadFile = async function (file) {
        if (file.size > FILE_MAX_BYTES) {
            throw new Error('文件不能超过 100MB');
        }
        return upload(fileUrl, file);
    };
})();
