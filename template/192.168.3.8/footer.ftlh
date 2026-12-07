<#-- 底部，所有页面共用，由公共外框引入 -->
<footer class="site-footer">
    <div class="container">
        <div class="footer-grid">
            <div class="footer-brand">
                <a class="brand" href="${rc.contextPath}${urls.home()}">
                    <span class="brand-mark">Y</span>
                    <span class="brand-name">${site.name}</span>
                </a>
                <p>把屏幕录成作品。4K 60 帧，系统声音、麦克风、人像一次录全，录完直接剪。</p>
            </div>
            <div class="footer-col">
                <h3>页面</h3>
                <a href="${rc.contextPath}${urls.home()}">首页</a>
                <#list nav as item>
                <a href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a>
                </#list>
            </div>
            <div class="footer-col">
                <h3>联系</h3>
                <#-- 邮箱和地址是示例，改成你自己的 -->
                <a href="mailto:support@yueya.cn">support@yueya.cn</a>
                <span class="footer-line">周一至周五 9:00–18:00</span>
                <a href="${rc.contextPath}${urls.category("lianxi")}">联系我们</a>
            </div>
        </div>
        <div class="footer-note">
            <span>&copy; ${site.name}</span>
            <#-- 备案号填在下面这一行 -->
            <span>备案号待填写</span>
        </div>
    </div>
</footer>
