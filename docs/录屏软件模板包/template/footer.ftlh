<#-- 网站底部，所有页面共用，由公共外框引入。源码地址在公共外框（layout.ftlh）最上面填 -->
<footer class="site-footer">
    <div class="container">
        <div class="footer-grid">
            <div class="footer-brand">
                <a class="brand" href="${rc.contextPath}${urls.home()}">
                    <img src="${rc.contextPath}/theme/img/logo.png" alt="" width="32" height="32">
                    <span>${site.name}</span>
                </a>
                <p>此工具为技术展示，永久免费。</p>
                <p class="footer-contact">
                    联系方式：123456<br>
                    微信号：未知
                </p>
            </div>
            <div class="footer-col">
                <h2>产品</h2>
                <ul>
                    <li><a href="${rc.contextPath}${urls.category("gongneng")}">功能介绍</a></li>
                    <li><a href="${rc.contextPath}${urls.category("xiazai")}">下载</a></li>
                    <li><a href="${rc.contextPath}${urls.category("gengxin")}">更新记录</a></li>
                </ul>
            </div>
            <div class="footer-col">
                <h2>帮助</h2>
                <ul>
                    <li><a href="${rc.contextPath}${urls.category("tutorial")}">使用教程</a></li>
                    <li><a href="${rc.contextPath}${urls.category("tutorial")}#wenti">常见问题</a></li>
                    <li>
                        <#if githubUrl?has_content>
                        <a href="${githubUrl}/issues" target="_blank" rel="noopener">问题反馈</a>
                        <#else>
                        <span>问题反馈</span>
                        </#if>
                    </li>
                </ul>
            </div>
            <div class="footer-col">
                <h2>开源</h2>
                <ul>
                    <li>
                        <#if githubUrl?has_content>
                        <a href="${githubUrl}" target="_blank" rel="noopener">GitHub 源码</a>
                        <#else>
                        <span>GitHub 源码</span>
                        </#if>
                    </li>
                    <li><a href="${rc.contextPath}${urls.category("kaiyuan")}">开源声明</a></li>
                    <li><a href="${rc.contextPath}${urls.category("kaiyuan")}#xukezheng">AGPL-3.0 许可证</a></li>
                </ul>
            </div>
        </div>
        <div class="footer-bottom">
            <span>© 2026 ${site.name}</span>
            <span>源码以 AGPL-3.0 许可证公开</span>
        </div>
    </div>
</footer>
