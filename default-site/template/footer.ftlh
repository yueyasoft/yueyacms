<#-- 底部，所有页面共用，由公共外框引入 -->
<footer class="site-footer">
    <div class="container">
        <div class="footer-grid">
            <div class="footer-brand">
                <a class="brand" href="${rc.contextPath}${urls.home()}">
                    <svg class="brand-mark" viewBox="0 0 24 24" aria-hidden="true"><path d="M20.5 14.6A9 9 0 019.4 3.5a9 9 0 1011.1 11.1z"/></svg>
                    <span class="brand-name">${site.name}</span>
                </a>
                <p>永久免费的开源建站系统。一套程序管多个网站，页面全部生成成静态文件，自带 https，装好就能用。</p>
            </div>
            <div class="footer-col">
                <h3>页面</h3>
                <#-- 导航里的栏目分两列排，栏目多了也不会拉成一长条 -->
                <div class="footer-links">
                    <a href="${rc.contextPath}${urls.home()}">首页</a>
                    <#list nav as item>
                    <a href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a>
                    </#list>
                </div>
            </div>
            <div class="footer-col">
                <h3>开源</h3>
                <#if githubUrl?has_content>
                <a href="${githubUrl}" target="_blank" rel="noopener">GitHub</a>
                <#else>
                <span class="footer-line">GitHub 即将开放</span>
                </#if>
                <a href="${rc.contextPath}${urls.search()}">站内搜索</a>
            </div>
        </div>
        <div class="footer-note">
            <span>&copy; ${site.name} · 永久免费</span>
            <#-- 备案号填在下面这一行，没有就把这一行删掉 -->
            <span>备案号待填写</span>
        </div>
    </div>
</footer>
