<#-- 下载（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">DOWNLOAD</p>
        <h1>下载</h1>
        <p>选你的系统，下载安装包，装好就能录。安装包地址在模板里改。</p>
    </div>
</section>

<div class="container">
    <div class="download-grid">
        <div class="download-card">
            <h2>Windows</h2>
            <p class="download-sub">适用于 Windows 10 / 11（64 位）</p>
            <ul class="specs">
                <li><b>版本</b>3.0.1</li>
                <li><b>大小</b>86 MB</li>
                <li><b>格式</b>.exe</li>
            </ul>
            <#-- 把 href="#" 换成安装包的地址（上传到附件里得到的 /upload/... 地址） -->
            <a class="btn btn-solid" href="#">下载 Windows 版</a>
        </div>
        <div class="download-card">
            <h2>macOS</h2>
            <p class="download-sub">适用于 macOS 12 及以上，Intel 与 Apple 芯片</p>
            <ul class="specs">
                <li><b>版本</b>3.0.1</li>
                <li><b>大小</b>92 MB</li>
                <li><b>格式</b>.dmg</li>
            </ul>
            <a class="btn btn-solid" href="#">下载 macOS 版</a>
        </div>
    </div>

    <section class="changelog">
        <h2>更新说明</h2>
        <div class="changelog-item">
            <span class="changelog-version">v3.0.1</span>
            <div>
                <p>修复了长时间录制后声音不同步的问题；提高了多显示器切换时的稳定性。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">v3.0.0</span>
            <div>
                <p>新增 4K 60 帧录制；系统声音和麦克风分轨保存；全新的编辑时间线。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">v2.8.0</span>
            <div>
                <p>新增摄像头人像叠加、字幕样式预设；导出速度提升。</p>
            </div>
        </div>
    </section>
</div>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>装好了？</h2>
            <p>看看四个环节都能做什么。</p>
        </div>
        <a class="btn btn-light" href="${rc.contextPath}${urls.category("gongneng")}">功能介绍</a>
    </div>
</section>
</@layout.page>
