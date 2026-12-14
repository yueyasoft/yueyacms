<#-- 功能介绍（单页栏目）：点击缩放排第一，配四段动图；下面是七段功能，截图和文字左右交替；最后是小细节卡片。
     动图、截图都在站点的 theme/img 文件夹。 -->
<#import "layout.ftlh" as layout>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="features.css">
<section class="page-hero">
    <div class="container">
        <h1>${category.name}</h1>
        <p>${site.name}能做的事，都在这一页。</p>
    </div>
</section>

<section class="features-zoom" id="suofang">
    <div class="container">
        <div class="zoom-panel">
            <div class="zoom-head">
                <span class="eyebrow">重点功能</span>
                <h2>点击缩放</h2>
                <p>录屏时像平常一样操作就行。录完以后，画面会自动放大到你每一次点击的位置，镜头在各处之间平滑移动。</p>
            </div>

            <div class="zoom-points">
                <div class="zoom-point">
                    <div class="thumb">
                        <img src="${rc.contextPath}/theme/img/suofang-dianji.gif" alt="点击自动放大的效果">
                    </div>
                    <div class="zoom-point-body">
                        <h3><i class="icon icon-zoom-in"></i>点击自动放大</h3>
                        <p>每点一下，画面就放大到点击的位置；一阵子没有新的点击，再自动缩回完整画面。放大比点击稍早一点开始，点下去的时候画面已经放大了大半。放大倍数可选 1.2x、1.5x、1.8x、2.0x。</p>
                    </div>
                </div>
                <div class="zoom-point">
                    <div class="thumb">
                        <img src="${rc.contextPath}/theme/img/suofang-gensui.gif" alt="镜头平滑跟随的效果">
                    </div>
                    <div class="zoom-point-body">
                        <h3><i class="icon icon-move"></i>镜头平滑跟随</h3>
                        <p>放大以后，鼠标在小范围里活动时镜头不动，移出这个范围镜头才平滑地跟过去，画面不会跟着手抖。连着点几个地方时不来回缩放，而是保持放大、直接平移到下一处。</p>
                    </div>
                </div>
                <div class="zoom-point">
                    <div class="thumb">
                        <img src="${rc.contextPath}/theme/img/suofang-dazi.gif" alt="打字时保持放大的效果">
                    </div>
                    <div class="zoom-point-body">
                        <h3><i class="icon icon-type"></i>打字时保持放大</h3>
                        <p>连续敲键盘时，软件知道你在打字：画面保持放大，并在原来的倍数上再放大 1.2 倍，比如 1.5x 会变成 1.8x，打完稍等一下才缩回去。只按一两下键不算打字。</p>
                    </div>
                </div>
                <div class="zoom-point">
                    <div class="thumb">
                        <img src="${rc.contextPath}/theme/img/suofang-mohu.gif" alt="运动模糊的效果">
                    </div>
                    <div class="zoom-point-body">
                        <h3><i class="icon icon-wind"></i>运动模糊</h3>
                        <p>镜头平移时沿移动方向带一点拖影，放大缩小时从中心向外带一点模糊。镜头动得越快越明显，不动就没有。不喜欢可以在设置里关掉。</p>
                    </div>
                </div>
            </div>

            <div class="zoom-foot">
                <p>这些效果是录完以后才加工进视频的。录制时软件只记下鼠标点在哪里、什么时候在敲键盘，不记按了哪个键，所以录的过程不受影响。加工时会显示进度，录得越长，等得越久。</p>
                <div class="zoom-foot-links">
                    <a class="link-arrow" href="${rc.contextPath}${urls.category("tutorial")}#suofang">看看怎么用<i class="icon icon-arrow-right"></i></a>
                </div>
            </div>
        </div>
    </div>
</section>

<div class="container">

    <section class="feature-row" id="moshi">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-monitor"></i></span>
            <h2>三种录制模式</h2>
            <p>想录哪里就录哪里。</p>
            <ul class="checklist">
                <li><strong>全屏录制</strong>：录下整个屏幕。</li>
                <li><strong>窗口录制</strong>：从列表里选一个窗口，只录它。</li>
                <li><strong>区域录制</strong>：在屏幕上拖动鼠标框出一块，只录这一块。</li>
            </ul>
            <p class="feature-row-note">录窗口和区域时，屏幕上有一圈边框提示录制范围，边框不会被录进视频。</p>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-zhujiemian.png" alt="主界面：三种录制模式">
        </figure>
    </section>

    <section class="feature-row" id="shengyin">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-volume"></i></span>
            <h2>系统声音和麦克风</h2>
            <p>电脑里放出来的声音和你说的话，可以只录一样，也可以同时录，软件会把两路声音混在一起。</p>
            <ul class="checklist">
                <li>系统声音、麦克风各有一个开关</li>
                <li>两路音量分别调节</li>
                <li>有多个麦克风时可以选用哪一个</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-yinpin.png" alt="设置里的音频页">
        </figure>
    </section>

    <section class="feature-row" id="shexiangtou">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-video"></i></span>
            <h2>摄像头画中画</h2>
            <p>打开摄像头开关，你的画面会出现在视频的角落，适合录讲解和教程。</p>
            <ul class="checklist">
                <li>位置：四个角任选</li>
                <li>大小：小、中、大、特大四档</li>
                <li>形状：圆形或方形</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-shexiangtou.png" alt="带摄像头画面的录屏效果">
        </figure>
    </section>

    <section class="feature-row" id="shubiao">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-pointer"></i></span>
            <h2>鼠标样式和点击效果</h2>
            <p>录屏里的鼠标可以换成更大、更清楚的样子，观众一眼就能找到。</p>
            <ul class="checklist">
                <li>8 套鼠标样式，大小从 1 倍到 5 倍</li>
                <li>平滑移动：抹掉手抖</li>
                <li>点击时鼠标缩一下，不动时自动隐藏</li>
                <li>点击效果：波纹、回声、聚光、爆点，10 种颜色</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-shubiao.png" alt="设置里的鼠标样式页">
        </figure>
    </section>

    <section class="feature-row" id="geshi">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-film"></i></span>
            <h2>输出格式和画质</h2>
            <p>常用的视频格式都能存，也可以直接存成动图，发到聊天软件和文档里很方便。</p>
            <ul class="checklist">
                <li>视频格式：MP4、MKV、AVI</li>
                <li>GIF 动图（没有声音）</li>
                <li>分辨率、码率都能调，帧率可选 24 / 30 / 60 帧</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-shipin.png" alt="设置里的视频页">
        </figure>
    </section>

    <section class="feature-row" id="xianka">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-cpu"></i></span>
            <h2>显卡加速</h2>
            <p>把“压缩视频”这件费力的事交给显卡来做，录制时电脑更流畅。</p>
            <ul class="checklist">
                <li>支持 NVIDIA、Intel、AMD 三家显卡</li>
                <li>默认自动挑选能用的显卡</li>
                <li>显卡用不了时自动改用软件编码，不影响录制</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-xianka.png" alt="编码器选项">
        </figure>
    </section>

    <section class="feature-row" id="kuaijiejian">
        <div class="feature-row-text">
            <span class="icon-box"><i class="icon icon-keyboard"></i></span>
            <h2>全局快捷键</h2>
            <p>不用切回软件窗口，按一下键盘就能控制录制。软件在后台、最小化时也管用。</p>
            <ul class="checklist">
                <li><strong>F9</strong>：开始 / 停止录制</li>
                <li><strong>F10</strong>：暂停 / 继续录制</li>
                <li>两个键都可以改：F1~F24，或 Ctrl / Alt / Shift / Win 加字母、数字</li>
            </ul>
        </div>
        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-kuaijiejian.png" alt="设置里的快捷键页">
        </figure>
    </section>

</div>

<section class="section section--soft" id="xijie">
    <div class="container">
        <div class="section-head">
            <h2>还有这些小细节</h2>
            <p>不起眼，但每次录屏都用得上。</p>
        </div>
        <div class="grid-3">
            <div class="card detail-card">
                <span class="icon-box"><i class="icon icon-clock"></i></span>
                <h3>开始前倒计时</h3>
                <p>点了开始，先倒数几秒再录，留出时间做准备。可选 3 秒、5 秒、10 秒，也可以关掉。</p>
            </div>
            <div class="card detail-card">
                <span class="icon-box"><i class="icon icon-monitor"></i></span>
                <h3>不碍事的计时条</h3>
                <p>录制时主窗口自动收起，屏幕右下角只留一个小计时条，带暂停和停止按钮。计时条不会被录进视频。</p>
            </div>
            <div class="card detail-card">
                <span class="icon-box"><i class="icon icon-folder"></i></span>
                <h3>保存位置随你定</h3>
                <p>默认保存到桌面，也可以在设置里换成别的文件夹。</p>
            </div>
            <div class="card detail-card">
                <span class="icon-box"><i class="icon icon-file"></i></span>
                <h3>自动起文件名</h3>
                <p>文件按 1-recording、2-recording 依次编号，不用每次起名字，也不会覆盖以前的录像。</p>
            </div>
            <div class="card detail-card">
                <span class="icon-box"><i class="icon icon-sliders"></i></span>
                <h3>设置会记住</h3>
                <p>各种开关和选项改一次就记住，下次打开软件还是你习惯的样子。</p>
            </div>
        </div>
    </div>
</section>
</@layout.page>
