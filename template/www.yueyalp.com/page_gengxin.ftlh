<#-- 更新记录（单页栏目）：一个版本一段，最新的在最上面。发新版时照注释里的样子加一段。
     源码的修改历史在 GitHub 上，地址在公共外框（layout.ftlh）最上面填 -->
<#import "layout.ftlh" as layout>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="changelog.css">
<section class="page-hero">
    <div class="container">
        <h1>${category.name}</h1>
        <p>每个版本新增了什么、改进了什么、修复了什么，都记在这里。</p>
    </div>
</section>

<div class="container changelog">

    <!--
        ==================== 发新版本时，照下面的样子加一段 ====================
        1. 把这段样板（从 article 开始到 article 结束）复制一份，贴到这段注释的下面、旧版本的上面；
        2. 改好版本号、日期和内容，用不到的小标题（新增 / 改进 / 修复）连同下面的列表一起删掉；
        3. 把旧版本上的 <span class="chip">最新版本</span> 这一行删掉。

        <article class="release" id="v1.1.0">
            <header class="release-meta">
                <h2>1.1.0</h2>
                <p class="release-date">2027-01-01</p>
                <span class="chip">最新版本</span>
            </header>
            <div class="release-body">
                <h3 class="release-tag tag-new">新增</h3>
                <ul class="bullets">
                    <li>新增了什么功能</li>
                </ul>
                <h3 class="release-tag tag-improve">改进</h3>
                <ul class="bullets">
                    <li>哪里变得更好用了</li>
                </ul>
                <h3 class="release-tag tag-fix">修复</h3>
                <ul class="bullets">
                    <li>修好了什么问题</li>
                </ul>
            </div>
        </article>
    -->

    <article class="release" id="v1.0.0">
        <header class="release-meta">
            <h2>1.0.0</h2>
            <p class="release-date">2026-12-10</p>
            <span class="chip">最新版本</span>
        </header>
        <div class="release-body">
            <p class="release-summary">第一个正式版本。</p>
            <h3 class="release-tag tag-new">新增</h3>
            <ul class="bullets">
                <li>三种录制模式：全屏、窗口、区域</li>
                <li>点击缩放：点击自动放大、镜头平滑跟随、打字时保持放大、运动模糊</li>
                <li>自定义鼠标：8 套样式，大小可调，平滑移动，多种点击效果</li>
                <li>系统声音和麦克风可以同时录，音量分别调节</li>
                <li>摄像头画中画：位置、大小、形状可调</li>
                <li>输出格式：MP4、MKV、AVI，以及 GIF 动图</li>
                <li>显卡加速：支持 NVIDIA、Intel、AMD 显卡，自动选择</li>
                <li>全局快捷键：F9 开始 / 停止，F10 暂停 / 继续，可以自己改</li>
                <li>录制前倒计时，录制中可以暂停和继续</li>
            </ul>
        </div>
    </article>

    <p class="changelog-foot">
        想看每一次修改的细节？源码的修改历史都在
        <#if layout.githubUrl?has_content>
        <a href="${layout.githubUrl}" target="_blank" rel="noopener">GitHub</a>
        <#else>
        GitHub
        </#if>
        上。
    </p>

</div>
</@layout.page>
