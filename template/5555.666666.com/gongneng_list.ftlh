<#-- 功能介绍（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">FEATURES</p>
        <h1>功能介绍</h1>
        <p>从录下来到发出去，一条线走完。四个环节都可以单独设置，互不打扰。</p>
    </div>
</section>

<section class="feature-blocks">
    <div class="container">

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">01 / 录制</p>
                <h2>全屏、窗口、区域，想录哪里录哪里</h2>
                <p>框选一块区域，或者锁定一个窗口，开录就是你要的画面。录制中随时暂停，接着录，最后拼成一段。</p>
                <ul class="checklist">
                    <li>全屏、窗口、自选区域三种方式</li>
                    <li>最高 4K 60 帧，鼠标高亮、键盘按键都能显示</li>
                    <li>摄像头人像可以和画面叠在一起</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>录制区域</span><span>1920 × 1080</span></div>
                    <div class="panel-mock-body">
                        <span class="panel-mock-frame"></span>
                        <span class="panel-mock-chip">全屏 / 窗口 / 区域</span>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">02 / 声音</p>
                <h2>系统声音和麦克风，各存一条</h2>
                <p>电脑里播放的声音、你的讲解，分开录成两条声轨。后期觉得配乐太吵、人声太小，单独调就行。</p>
                <ul class="checklist">
                    <li>系统声音、麦克风分别录制</li>
                    <li>两条声轨单独调音量</li>
                    <li>支持外接声卡和耳机麦克风</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>声轨</span><span>2 条</span></div>
                    <div class="panel-mock-body">
                        <div class="meter"><span style="width:68%"></span><b>系统声音</b></div>
                        <div class="meter"><span style="width:42%"></span><b>麦克风</b></div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">03 / 编辑</p>
                <h2>录完不用换软件，当场剪完</h2>
                <p>把不要的片段剪掉，前后拼起来，加字幕、加箭头、调音量，都在同一个窗口里做完。</p>
                <ul class="checklist">
                    <li>剪切、删除、拼接</li>
                    <li>字幕、箭头、高亮框</li>
                    <li>倍速播放、局部放大</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>时间线</span><span>00:00 / 12:48</span></div>
                    <div class="panel-mock-body">
                        <div class="timeline">
                            <span style="width:18%"></span><span style="width:26%"></span><span style="width:12%"></span><span style="width:22%"></span>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">04 / 导出</p>
                <h2>想发哪就导哪，没有水印</h2>
                <p>高清 MP4 发给客户，小一点的 H.265 传网盘，GIF 丢进聊天窗口。分辨率、帧率、码率都能自己设。</p>
                <ul class="checklist">
                    <li>MP4、H.265、GIF 三种格式</li>
                    <li>分辨率、帧率、码率可调</li>
                    <li>导出无水印、无时长限制</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>导出</span><span>完成</span></div>
                    <div class="panel-mock-body">
                        <div class="chips"><span>MP4</span><span>H.265</span><span>GIF</span></div>
                        <div class="progress"><span style="width:100%"></span></div>
                    </div>
                </div>
            </div>
        </div>

    </div>
</section>

<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>先从录一段开始。</h2>
            <p>安装包不大，装好就能用。</p>
        </div>
        <a class="btn btn-light" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
    </div>
</section>
</@layout.page>
