<#-- 开源声明（单页栏目）：源码地址、许可证、用到的技术、致谢。源码地址在公共外框（layout.ftlh）最上面填 -->
<#import "layout.ftlh" as layout>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="opensource.css">
<section class="page-hero">
    <div class="container">
        <h1>${category.name}</h1>
        <p>${site.name}的源码全部公开。这一页说明源码在哪里、你可以拿它做什么，以及我们要感谢谁。</p>
    </div>
</section>

<div class="container oss-page">

    <section class="card source-card" id="yuanma">
        <div class="source-card-icon"><i class="icon icon-github"></i></div>
        <div class="source-card-text">
            <h2>源码在 GitHub</h2>
            <p>全部源码和修改历史都在这里。想知道哪个功能是怎么做的，直接翻代码。</p>
            <#if layout.githubUrl?has_content>
            <p class="source-url"><a href="${layout.githubUrl}" target="_blank" rel="noopener">${layout.githubUrl}</a></p>
            </#if>
        </div>
        <#if layout.githubUrl?has_content>
        <a class="btn btn-primary" href="${layout.githubUrl}" target="_blank" rel="noopener">
            去 GitHub 看源码
            <i class="icon icon-arrow-right"></i>
        </a>
        <#else>
        <span class="btn btn-primary btn-off">
            去 GitHub 看源码
            <i class="icon icon-arrow-right"></i>
        </span>
        </#if>
    </section>

    <section class="oss-block" id="xukezheng">
        <h2>许可证：AGPL-3.0</h2>
        <p>${site.name}采用 AGPL-3.0 许可证，全称是“GNU Affero 通用公共许可证第 3 版”。用大白话说，就是下面这几条：</p>
        <div class="grid-3 license-grid">
            <div class="card license-card">
                <h3>你可以</h3>
                <ul class="checklist">
                    <li>免费使用，个人和公司都可以</li>
                    <li>查看全部源码</li>
                    <li>修改源码</li>
                    <li>把原版或者你改过的版本分享给别人</li>
                </ul>
            </div>
            <div class="card license-card">
                <h3>你需要</h3>
                <ul class="bullets">
                    <li>保留原有的版权说明和许可证</li>
                    <li>把改过的版本分享给别人时，同样用 AGPL-3.0 公开你的源码</li>
                    <li>把改过的版本做成网络服务给别人用时，也要公开你的源码</li>
                </ul>
            </div>
            <div class="card license-card">
                <h3>请注意</h3>
                <ul class="bullets">
                    <li>软件按“现在的样子”提供，不附带任何担保</li>
                    <li>上面只是帮助理解的简单说明，具体以许可证原文为准</li>
                </ul>
            </div>
        </div>
        <p class="oss-note">
            <a class="link-arrow" href="https://www.gnu.org/licenses/agpl-3.0.html" target="_blank" rel="noopener">阅读许可证原文（英文）<i class="icon icon-arrow-right"></i></a>
        </p>
    </section>

    <section class="oss-block" id="jishu">
        <h2>用到的技术</h2>
        <p>${site.name}是一件技术展示作品。下面是它各个部分的做法，对应的代码都能在源码里找到。</p>
        <dl class="tech-list">
            <div>
                <dt>开发语言</dt>
                <dd>C++17</dd>
            </div>
            <div>
                <dt>界面</dt>
                <dd>Qt 6</dd>
            </div>
            <div>
                <dt>画面采集</dt>
                <dd>Windows 的桌面复制接口 DXGI，不可用时改用 GDI</dd>
            </div>
            <div>
                <dt>摄像头叠加</dt>
                <dd>Direct3D 11，用显卡把摄像头画面叠到屏幕画面上</dd>
            </div>
            <div>
                <dt>声音采集</dt>
                <dd>Windows 的音频接口 WASAPI，系统声音和麦克风两路混在一起</dd>
            </div>
            <div>
                <dt>视频编码</dt>
                <dd>FFmpeg，H.264 和 H.265，支持 NVIDIA、Intel、AMD 显卡编码</dd>
            </div>
            <div>
                <dt>点击缩放</dt>
                <dd>录制时记下鼠标和键盘操作，录完以后逐帧算出镜头位置，再重新生成视频</dd>
            </div>
        </dl>
    </section>

    <section class="oss-block" id="zhixie">
        <h2>致谢</h2>
        <p>${site.name}用到了下面这些开源项目，感谢它们的作者。</p>
        <ul class="thanks-list">
            <li class="card thanks-card thanks-card--main">
                <h3>
                    <a href="https://github.com/webadderallorg/Recordly" target="_blank" rel="noopener">Recordly</a>
                    <span class="chip chip--line">AGPL-3.0</span>
                </h3>
                <p>作者 @webadderall。点击缩放的镜头算法、运动模糊的规则、自定义鼠标的画法和大部分鼠标图片，都移植或取自这个项目。在它的基础上，我们调整了放大和缩小的时机，并加上了自己的“打字时保持放大”。</p>
            </li>
            <li class="card thanks-card">
                <h3>
                    <a href="https://www.qt.io/" target="_blank" rel="noopener">Qt</a>
                    <span class="chip chip--line">LGPL-3.0</span>
                </h3>
                <p>软件的界面是用它做的。</p>
            </li>
            <li class="card thanks-card">
                <h3>
                    <a href="https://ffmpeg.org/" target="_blank" rel="noopener">FFmpeg</a>
                    <span class="chip chip--line">GPL / LGPL</span>
                </h3>
                <p>负责视频和声音的压缩、保存，其中包含 x264、x265 两个编码器。</p>
            </li>
            <li class="card thanks-card">
                <h3>
                    <a href="https://github.com/ful1e5/BreezeX_Cursor" target="_blank" rel="noopener">BreezeX Cursor</a>
                    <span class="chip chip--line">GPL-3.0</span>
                </h3>
                <p>作者 ful1e5。“Linux”这套鼠标样式的图片来自它。</p>
            </li>
            <li class="card thanks-card">
                <h3>
                    <a href="https://github.com/lzlrd/comixcursors" target="_blank" rel="noopener">ComixCursors</a>
                    <span class="chip chip--line">GPL-3.0</span>
                </h3>
                <p>作者 Jens Luetkens 等。“像素手套”这套鼠标样式的图片来自它。</p>
            </li>
            <li class="card thanks-card">
                <h3>
                    <a href="https://feathericons.com/" target="_blank" rel="noopener">Feather Icons</a>
                    <span class="chip chip--line">MIT</span>
                </h3>
                <p>本网站上的线条图标来自它。</p>
            </li>
        </ul>
    </section>

</div>
</@layout.page>
