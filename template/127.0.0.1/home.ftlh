<#-- 首页模板 -->
<#import "layout.ftlh" as layout>
<@layout.page title=site.title!"永久免费的开源建站系统" description="月涯CMS：永久免费的开源建站系统。一套程序管多个网站，页面全部生成成静态文件，自带 https，不用另外装别的软件。">
<section class="hero">
    <div class="container hero-inner">
        <div class="hero-text">
            <p class="eyebrow">OPEN SOURCE · 永久免费</p>
            <h1>月涯CMS<br><em>永久免费</em>的开源建站系统</h1>
            <p class="lead">一套程序管多个网站。栏目、内容、模板都在后台管，页面全部生成成静态文件，自带 https，装好就能用。</p>
            <div class="hero-actions">
                <a class="btn btn-gold" href="${rc.contextPath}${urls.category("xiazai")}">立即下载</a>
                <@layout.github style="btn-line" />
            </div>
            <div class="hero-meta">
                <span>JAVA 17</span><span>MYSQL 8</span><span>不用 NGINX</span>
            </div>
        </div>
        <div class="mock" aria-hidden="true">
            <div class="mock-top"><i></i><i></i><i></i><span>后台 · 生成静态</span></div>
            <div class="mock-body">
                <div class="mock-row"><b>生成首页</b><span>1 个页面</span><em>完成</em></div>
                <div class="mock-row"><b>生成栏目</b><span>26 个页面</span><em>完成</em></div>
                <div class="mock-row"><b>生成内容</b><span>1,280 个页面</span><em>完成</em></div>
                <div class="mock-row"><b>生成标签</b><span>94 个页面</span><em>完成</em></div>
                <div class="mock-row"><b>生成地图</b><span>sitemap + robots</span><em>完成</em></div>
            </div>
            <div class="mock-foot"><span>www.example.com</span><span>全部是 .html 静态文件</span></div>
        </div>
    </div>
</section>

<section class="features">
    <div class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">FEATURES</p>
                <h2>建站要用的，都做好了</h2>
            </div>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("gongneng")}">全部功能</a>
        </div>
        <div class="feature-grid">
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="4" width="8" height="7"/><rect x="13" y="4" width="8" height="7"/><rect x="3" y="13" width="8" height="7"/><rect x="13" y="13" width="8" height="7"/></svg>
                <h3>一套程序，多个网站</h3>
                <p>一个域名一个站点，各有各的栏目、内容、模板和数据表，互不相干。</p>
            </a>
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M4 5h16M4 10h16M4 15h10M4 20h6"/></svg>
                <h3>八种栏目类型</h3>
                <p>文章、产品、软件下载、图片集、视频、招聘、案例、单页，建栏目时选一种，要填的项目自动备好。</p>
            </a>
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M8 7l-5 5 5 5M16 7l5 5-5 5M13.5 4l-3 16"/></svg>
                <h3>模板在后台直接改</h3>
                <p>建栏目时选模板，几个栏目可以共用一套；页头、底部是公用的，写错了不会保存。</p>
            </a>
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M6 3h9l4 4v14H6z"/><path d="M15 3v4h4M9 12h7M9 16h7"/></svg>
                <h3>页面全部是静态文件</h3>
                <p>首页、栏目页、内容页、标签页都生成成 .html 文件，访客打开的就是文件本身。</p>
            </a>
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="5" y="11" width="14" height="9"/><path d="M8 11V8a4 4 0 018 0v3"/></svg>
                <h3>自带 https</h3>
                <p>在后台给站点传上证书就开启 https，不用另外装 nginx，程序自己就能对外访问。</p>
            </a>
            <a class="feature" href="${rc.contextPath}${urls.category("gongneng")}">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="11" cy="11" r="6"/><path d="M16 16l5 5"/></svg>
                <h3>收录要用的都有</h3>
                <p>网站地图、robots 文件、标签页、站内搜索、友情链接，每个页面都能单独填标题、关键词、描述。</p>
            </a>
        </div>
    </div>
</section>

<section class="stats">
    <div class="container stats-inner">
        <div class="stat"><b>8 种</b><span>栏目类型</span></div>
        <div class="stat"><b>1 站 1 套表</b><span>每个站点的内容分开存</span></div>
        <div class="stat"><b>.html</b><span>前台页面全部是静态文件</span></div>
        <div class="stat"><b>0 元</b><span>永久免费，开源</span></div>
    </div>
</section>

<section class="news">
    <div class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">CHANGELOG</p>
                <h2>更新动态</h2>
            </div>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("dongtai")}">全部动态</a>
        </div>
        <@contentList category="dongtai" order="latest" count=5 ; items>
        <#if items?size == 0>
        <div class="empty">还没有更新动态</div>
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

<@layout.cta title="现在就装一套试试。" text="下载、建数据库、填配置、启动，几分钟就能打开后台。" />
<#include "links.ftlh">
</@layout.page>
