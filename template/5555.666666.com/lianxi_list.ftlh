<#-- 联系我们（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">CONTACT</p>
        <h1>联系我们</h1>
        <p>使用问题、企业采购、合作洽谈，都可以直接写邮件给我们，工作日当天回复。</p>
    </div>
</section>

<div class="container">
    <div class="contact-grid">
        <div class="contact-card">
            <p class="block-label">技术支持</p>
            <a href="mailto:support@yueya.cn">support@yueya.cn</a>
            <p>安装、录制、导出遇到的问题，附上系统版本和截图，回复更快。</p>
        </div>
        <div class="contact-card">
            <p class="block-label">商务合作</p>
            <a href="mailto:business@yueya.cn">business@yueya.cn</a>
            <p>企业采购、批量授权、渠道合作，说明需求和使用人数。</p>
        </div>
        <div class="contact-card">
            <p class="block-label">工作时间</p>
            <span class="contact-strong">周一至周五 9:00–18:00</span>
            <p>周末和节假日的邮件，上班后统一处理。</p>
        </div>
        <div class="contact-card">
            <p class="block-label">公司地址</p>
            <span class="contact-strong">这里填你的地址</span>
            <p>来访请提前邮件预约。</p>
        </div>
    </div>
</div>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>先装上试试？</h2>
            <p>免费下载，几分钟装好。</p>
        </div>
        <a class="btn btn-light" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
    </div>
</section>
</@layout.page>
