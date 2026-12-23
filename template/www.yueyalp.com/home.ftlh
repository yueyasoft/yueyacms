<#-- 首页模板。上面是第一屏（大标题、两个按钮、一段点击缩放的演示视频），
     下面是"点击缩放"的左右对比，再下面是一排功能卡片，点进去看功能介绍。
     视频是后台「文件管理」里的附件，图片在站点的 theme/img 文件夹。 -->
<#import "layout.ftlh" as layout>
<@layout.page title=site.title!"" keywords=site.keywords!"" description=site.description!"" activeId=0 css="home.css" friendLinks=true>
<section class="hero">
    <div class="container hero-inner">
        <div class="hero-text">
            <div class="chip-row">
                <span class="chip">永久免费</span>
                <span class="chip">开源</span>
                <span class="chip">无水印</span>
            </div>
            <h1>点一下鼠标，<br>画面自动放大</h1>
            <p class="hero-lead">${site.name}是一款 Windows 录屏软件。录屏时点到哪里，镜头就平滑地推到哪里。</p>
            <div class="hero-actions">
                <a class="btn btn-primary btn-lg" href="${rc.contextPath}${urls.category("xiazai")}">
                    <i class="icon icon-download"></i>
                    免费下载
                </a>
                <@layout.github style="btn-ghost btn-lg" />
            </div>
            <p class="hero-note">适用于 64 位 Windows 10 / 11</p>
        </div>

        <figure class="shot">
            <video src="${rc.contextPath}/upload/202612/2781c99544e74ffda491d550f30eb2a3.mp4" autoplay muted loop playsinline
                   aria-label="点击缩放效果演示"></video>
        </figure>
    </div>
</section>

<section class="zoom-section" id="suofang">
    <div class="container">
        <div class="zoom-panel">
            <div class="zoom-head">
                <span class="eyebrow">重点功能</span>
                <h2><span class="keep">点击缩放：</span><span class="keep">像有人在帮你推镜头</span></h2>
                <p>同一段操作，开和不开的区别。效果在你点“停止”以后自动加工进视频，不用自己剪辑。</p>
            </div>

            <#-- 左右对比：没开 / 开了 -->
            <div class="zoom-compare">
                <figure>
                    <div class="shot">
                        <video src="${rc.contextPath}/upload/202612/1a1c100bc0e74aa7855d0525b3c9a67e.mp4" autoplay muted loop playsinline
                               aria-label="没开点击缩放的录屏"></video>
                    </div>
                    <figcaption>
                        <span class="zoom-tag">没开点击缩放</span>
                        观众要自己找你点了哪里
                    </figcaption>
                </figure>
                <figure>
                    <div class="shot">
                        <video src="${rc.contextPath}/upload/202612/2aec0585617d448ca05ba660baf3752e.mp4" autoplay muted loop playsinline
                               aria-label="开了点击缩放的录屏"></video>
                    </div>
                    <figcaption>
                        <span class="zoom-tag zoom-tag--on">开了点击缩放</span>
                        镜头自动推到点击的位置
                    </figcaption>
                </figure>
            </div>

            <div class="zoom-foot">
                <p>点击放大、镜头跟随、打字放大、运动模糊，每一项的细节都在功能介绍里。</p>
                <div class="zoom-foot-links">
                    <a class="link-arrow" href="${rc.contextPath}${urls.category("tutorial")}#suofang">怎么使用<i class="icon icon-arrow-right"></i></a>
                    <a class="link-arrow" href="${rc.contextPath}${urls.category("gongneng")}#suofang">了解细节<i class="icon icon-arrow-right"></i></a>
                </div>
            </div>
        </div>
    </div>
</section>

<section class="section section--soft">
    <div class="container">
        <div class="section-head">
            <h2>录屏该有的，也都有</h2>
        </div>

        <div class="grid-4">
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#moshi">
                <h3><i class="icon icon-monitor"></i>三种录制模式</h3>
                <p>全屏、单个窗口、自选区域，想录哪里就录哪里。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#shengyin">
                <h3><i class="icon icon-volume"></i>系统声音和麦克风</h3>
                <p>电脑里的声音和你说的话可以同时录，音量各调各的。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#shexiangtou">
                <h3><i class="icon icon-video"></i>摄像头画中画</h3>
                <p>把自己的画面放在视频角落，圆形方形都行，位置大小可调。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#shubiao">
                <h3><i class="icon icon-pointer"></i>8 套鼠标样式</h3>
                <p>换一个更大更清楚的鼠标，还能抹掉手抖、点击时加波纹。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#geshi">
                <h3><i class="icon icon-film"></i>导出动图</h3>
                <p>除了 MP4、MKV、AVI，还能直接存成 GIF 动图。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#xianka">
                <h3><i class="icon icon-cpu"></i>显卡加速</h3>
                <p>自动用 NVIDIA、Intel、AMD 显卡压缩视频，录制时电脑更流畅。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#kuaijiejian">
                <h3><i class="icon icon-keyboard"></i>全局快捷键</h3>
                <p>F9 开始和停止，F10 暂停和继续，也可以改成自己顺手的键。</p>
            </a>
            <a class="feature-card" href="${rc.contextPath}${urls.category("gongneng")}#xijie">
                <h3><i class="icon icon-clock"></i>倒计时和计时条</h3>
                <p>开始前倒数几秒让你做好准备，录制时只留一个小计时条。</p>
            </a>
        </div>

        <div class="section-foot">
            <a class="btn btn-ghost" href="${rc.contextPath}${urls.category("gongneng")}">
                查看全部功能
                <i class="icon icon-arrow-right"></i>
            </a>
        </div>
    </div>
</section>

</@layout.page>
