<#-- 首页模板 -->
<#import "layout.ftlh" as layout>
<@layout.page title=site.title!"把屏幕，录成作品" description="月涯录屏：4K 60 帧录屏，系统声音、麦克风、人像一次录全，录完直接剪，导出无水印。">
<section class="hero">
    <div class="container hero-inner">
        <div class="hero-text">
            <p class="eyebrow">SCREEN RECORDER · 4K / 60FPS</p>
            <h1>把屏幕，<br>录成作品。</h1>
            <p class="lead">月涯录屏把屏幕画面、系统声音、麦克风和人像一次录全。录完直接剪，导出即分享，不留水印。</p>
            <div class="hero-actions">
                <a class="btn btn-solid" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
                <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("gongneng")}">看看功能</a>
            </div>
            <div class="hero-meta">
                <span>WINDOWS</span><span>MACOS</span><span>无需注册</span>
            </div>
        </div>
        <div class="mock" aria-hidden="true">
            <div class="mock-top"><i></i><i></i><i></i><span>REC · 00:12:48</span></div>
            <div class="mock-body">
                <div class="mock-stage">
                    <span class="mock-chip">全屏 · 3840 × 2160</span>
                    <span class="mock-dot"></span>
                    <div class="mock-line" style="width:72%"></div>
                    <div class="mock-line" style="width:88%"></div>
                    <div class="mock-line" style="width:56%"></div>
                    <div class="mock-line" style="width:80%"></div>
                    <div class="mock-line" style="width:38%"></div>
                </div>
                <div class="mock-side">
                    <span>4K</span><span>60FPS</span><span>H.265</span><span>双声轨</span><span>无水印</span>
                </div>
            </div>
            <div class="mock-foot"><span>系统声音</span><span>麦克风</span><span>录制中</span></div>
        </div>
    </div>
</section>

<section class="features">
    <div class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">FEATURES</p>
                <h2>该有的都有，水印没有</h2>
            </div>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("gongneng")}">全部功能</a>
        </div>
        <div class="feature-grid">
            <div class="feature">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="5" width="18" height="14" rx="1"/><path d="M10 9l5 3-5 3z"/></svg>
                <h3>4K 60 帧录屏</h3>
                <p>全屏、窗口、自选区域都能录，画面和鼠标轨迹清楚不糊。</p>
            </div>
            <div class="feature">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M4 10v4h4l5 4V6l-5 4H4z"/><path d="M16 9a4 4 0 010 6"/></svg>
                <h3>声音分开录</h3>
                <p>系统声音和麦克风各存一条声轨，后期想调哪条调哪条。</p>
            </div>
            <div class="feature">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="6" cy="7" r="2.5"/><circle cx="6" cy="17" r="2.5"/><path d="M8.2 8.6L20 17M8.2 15.4L20 7"/></svg>
                <h3>录完直接剪</h3>
                <p>剪切、拼接、加字幕、调音量，不用再装剪辑软件。</p>
            </div>
            <div class="feature">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M12 3v12"/><path d="M7 10l5 5 5-5"/><path d="M4 19h16"/></svg>
                <h3>导出无水印</h3>
                <p>MP4、H.265、GIF 随便选，分辨率自己定，没有水印。</p>
            </div>
        </div>
    </div>
</section>

<section class="stats">
    <div class="container stats-inner">
        <div class="stat"><b>4K / 60FPS</b><span>画面规格</span></div>
        <div class="stat"><b>3 路</b><span>系统声音、麦克风、人像</span></div>
        <div class="stat"><b>0</b><span>水印</span></div>
        <div class="stat"><b>10 分钟</b><span>从安装到出片</span></div>
    </div>
</section>

<section class="news">
    <div class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">NEWS</p>
                <h2>新闻</h2>
            </div>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("xinwen")}">全部新闻</a>
        </div>
        <@contentList category="xinwen" order="latest" count=3 ; items>
        <#if items?size == 0>
        <div class="empty">还没有新闻</div>
        <#else>
        <ul class="news-list">
            <#list items as item>
            <li class="news-item">
                <span class="news-date">${item.publishAtText}</span>
                <div class="news-text">
                    <h3><a href="${rc.contextPath}${urls.content(item)}">${item.title}</a></h3>
                    <#if item.description??>
                    <p>${item.description}</p>
                    </#if>
                </div>
                <span class="news-arrow">&#8594;</span>
            </li>
            </#list>
        </ul>
        </#if>
        </@contentList>
    </div>
</section>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>现在就录第一段。</h2>
            <p>免费下载，Windows 和 macOS 都有。</p>
        </div>
        <a class="btn btn-light" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
    </div>
</section>
<#include "links.ftlh">
</@layout.page>
