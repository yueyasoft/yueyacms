<#-- 下载（单页栏目）：不发内容，整页写在这里。category 是当前栏目。
     下载地址、版本号、GitHub 地址都在公共外框（layout.ftlh）最上面填，这里不用改 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">DOWNLOAD</p>
        <h1>下载</h1>
        <p>永久免费，下载下来就是完整的，没有收费版，也没有功能限制。</p>
    </div>
</section>

<div class="container">
    <div class="download-grid">
        <div class="download-card">
            <h2>安装包</h2>
            <p class="download-sub">解压后填好数据库设置，双击启动就能用</p>
            <ul class="specs">
                <li><b>版本</b><#if layout.version?has_content>${layout.version}<#else>即将发布</#if></li>
                <li><b>费用</b>免费</li>
                <li><b>格式</b>.zip</li>
            </ul>
            <#if layout.downloadUrl?has_content>
            <a class="btn btn-solid" href="${layout.downloadUrl}">下载安装包</a>
            <#else>
            <span class="btn btn-solid btn-off">安装包即将发布</span>
            </#if>
        </div>
        <div class="download-card">
            <h2>源代码</h2>
            <p class="download-sub">全部代码放在 GitHub 上，可以自己看、自己改、自己编译</p>
            <ul class="specs">
                <li><b>语言</b>Java 17</li>
                <li><b>框架</b>Spring Boot、MyBatis、FreeMarker</li>
                <li><b>编译</b>双击 编译.bat</li>
            </ul>
            <@layout.github style="btn-solid" />
        </div>
    </div>

    <section class="changelog">
        <h2>运行需要什么</h2>
        <div class="changelog-item">
            <span class="changelog-version">Java</span>
            <div>
                <p>Java 17 或更高版本。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">数据库</span>
            <div>
                <p>MySQL 8。数据库要自己先建好一个空的，程序会在里面自动建表。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">端口</span>
            <div>
                <p>默认用 80 端口，https 用 443 端口。被别的程序占着的话，可以在设置文件里换。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">别的软件</span>
            <div>
                <p>不需要。不用装 nginx，也不用装别的网站服务软件，程序自己就能对外访问。</p>
            </div>
        </div>
    </section>
</div>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>下载好了？</h2>
            <p>照着安装教程，五步就能打开后台。</p>
        </div>
        <div class="cta-actions">
            <a class="btn btn-gold" href="${rc.contextPath}${urls.category("anzhuang")}">看安装教程</a>
        </div>
    </div>
</section>
</@layout.page>
