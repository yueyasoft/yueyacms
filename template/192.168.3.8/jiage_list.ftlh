<#-- 价格（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">PRICING</p>
        <h1>价格</h1>
        <p>先免费用，觉得顺手再升级。所有版本都不加水印，导出不锁时长。</p>
    </div>
</section>

<div class="container">
    <div class="price-grid">
        <div class="price-card">
            <h2>免费版</h2>
            <p class="amount">0</p>
            <p class="per">永久免费</p>
            <ul>
                <li>1080p 30 帧录制</li>
                <li>系统声音、麦克风</li>
                <li>基础剪辑、字幕</li>
                <li>无水印导出 MP4</li>
                <li>单次录制最长 30 分钟</li>
            </ul>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
        </div>
        <div class="price-card featured">
            <h2>专业版</h2>
            <p class="amount">199</p>
            <p class="per">元 / 年</p>
            <ul>
                <li>4K 60 帧录制</li>
                <li>双声轨、人像叠加</li>
                <li>全部剪辑功能</li>
                <li>不限时长、无水印</li>
                <li>优先支持</li>
            </ul>
            <#-- 购买链接换成你自己的 -->
            <a class="btn btn-light" href="#">立即购买</a>
        </div>
        <div class="price-card">
            <h2>团队版</h2>
            <p class="amount">799</p>
            <p class="per">元 / 年 · 5 个名额</p>
            <ul>
                <li>专业版的全部功能</li>
                <li>5 个账号统一管理</li>
                <li>统一素材和字幕样式</li>
                <li>优先支持、可开票</li>
            </ul>
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("lianxi")}">联系我们</a>
        </div>
    </div>
    <p class="price-note">价格按年计费，付款后立即生效；支持微信、支付宝，团队版可开增值税发票。</p>
</div>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>先试用，再决定。</h2>
            <p>免费版功能完整，装上就能录。</p>
        </div>
        <a class="btn btn-light" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
    </div>
</section>
</@layout.page>
