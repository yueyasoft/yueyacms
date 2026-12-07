<#-- 开源说明（单页栏目）：不发内容，整页写在这里。category 是当前栏目。
     开源协议叫什么名字，定下来以后改下面"开源协议"那一格里的文字 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">OPEN SOURCE</p>
        <h1>开源说明</h1>
        <p>月涯CMS 是开源系统，免费给所有人使用，永久免费。</p>
    </div>
</section>

<div class="container">
    <div class="open-grid">
        <div class="open-card">
            <p class="block-label">01 / 费用</p>
            <h2>永久免费</h2>
            <p>下载、安装、使用都不收费。没有收费版，没有功能限制，也不限制建多少个站点。</p>
        </div>
        <div class="open-card">
            <p class="block-label">02 / 代码</p>
            <h2>全部公开</h2>
            <p>全部代码放在 GitHub 上，谁都可以看、可以下载、可以自己编译。</p>
            <@layout.github style="btn-ghost" />
        </div>
        <div class="open-card">
            <p class="block-label">03 / 开源协议</p>
            <h2>随代码一起公布</h2>
            <p>具体的开源协议和代码一起放在 GitHub 上，以那里写的为准。</p>
        </div>
        <div class="open-card">
            <p class="block-label">04 / 反馈</p>
            <h2>有问题在 GitHub 上提</h2>
            <p>用的时候遇到问题、想要什么功能，可以在 GitHub 的项目页面上提出来。</p>
        </div>
    </div>
</div>

<@layout.cta title="拿去用吧。" text="永久免费，下载下来就是完整的。" />
</@layout.page>
