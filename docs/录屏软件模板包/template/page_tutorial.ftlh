<#-- 使用教程（单页栏目）：左边本页目录，右边正文。视频、截图在「文件管理」和 theme/img 里 -->
<#import "layout.ftlh" as layout>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="tutorial.css">
<section class="page-hero">
    <div class="container">
        <h1>${category.name}</h1>
        <p>第一次用？照着下面做，三步就能录出第一段视频。</p>
    </div>
</section>

<div class="container tutorial-layout">

    <nav class="toc" aria-label="本页目录">
        <h2>本页目录</h2>
        <a href="#shipin">视频教程</a>
        <a href="#kuaisu">三步录一段视频</a>
        <a href="#suofang">点击缩放怎么用</a>
        <a href="#shubiao">换鼠标样式</a>
        <a href="#shexiangtou">开摄像头</a>
        <a href="#kuaijiejian">快捷键</a>
        <a href="#dongtu">导出动图</a>
        <a href="#wenti">常见问题</a>
    </nav>

    <div class="tutorial-content">

        <section class="tutorial-section" id="shipin">
            <h2>视频教程</h2>
            <p class="tutorial-intro">两分钟看完怎么用，下面是图文详解。</p>
            <figure class="shot shot--flat tutorial-video">
                <video src="${rc.contextPath}/upload/202612/04a6330eabe746b395519961ccbc0c33.mp4" controls preload="none" playsinline
                       poster="${rc.contextPath}/theme/img/jiaocheng-shipin-fengmian.jpg"
                       aria-label="使用教程视频"></video>
            </figure>
        </section>

        <section class="tutorial-section" id="kuaisu">
            <h2>三步录一段视频</h2>
            <ol class="tutorial-steps">
                <li>
                    <h3>选录制模式</h3>
                    <p>打开${site.name}，在“录制模式”里选一种：</p>
                    <ul class="bullets">
                        <li><strong>全屏录制</strong>：录整个屏幕，不用再选别的。</li>
                        <li><strong>窗口录制</strong>：在右边的“选择窗口”列表里，点一下要录的窗口。</li>
                        <li><strong>区域录制</strong>：点右边的“选择区域”，在屏幕上按住鼠标拖出要录的范围。想取消就按 Esc。</li>
                    </ul>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-1-moshi.png" alt="在主界面选择录制模式">
                    </figure>
                </li>
                <li>
                    <h3>点“开始录制”</h3>
                    <p>“录制设置”里有四个开关：摄像头、麦克风、系统声音、点击缩放，按需要打开。然后点右边蓝色的“开始录制”按钮。</p>
                    <p>软件窗口会自动收起来，屏幕上倒数 3 秒，然后开始录。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-2-kaishi.png" alt="打开需要的开关，再点开始录制">
                    </figure>
                </li>
                <li>
                    <h3>录完点“停止”</h3>
                    <p>录制的时候，屏幕右下角有一个小计时条，显示已经录了多久，上面有“暂停”和“停止”两个小按钮。录完点“停止”，或者按键盘上的 <kbd>F9</kbd>。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-3-tingzhi.png" alt="屏幕右下角的录制计时条">
                    </figure>
                    <p>看到“录制完成，文件已保存。”就录好了。点“打开文件夹”可以直接找到视频。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-4-wancheng.png" alt="录制完成的提示">
                    </figure>
                </li>
            </ol>
        </section>

        <section class="tutorial-section" id="suofang">
            <h2>点击缩放怎么用</h2>
            <p class="tutorial-intro">打开一个开关就行，剩下的软件自动完成。</p>
            <ol class="tutorial-steps">
                <li>
                    <h3>打开“点击缩放”开关</h3>
                    <p>在主界面的“录制设置”里，把最下面的“点击缩放”打开。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-5-suofang-kaiguan.png" alt="主界面上的点击缩放开关">
                    </figure>
                </li>
                <li>
                    <h3>像平常一样录屏</h3>
                    <p>点“开始录制”，该点哪里就点哪里。录的时候屏幕上不会有任何变化，软件只是在记你点了哪里。</p>
                </li>
                <li>
                    <h3>停止后等它处理完</h3>
                    <p>点“停止”以后，等“正在处理画面效果…”的进度条走完，保存下来的视频就带缩放效果了。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-6-chuli.png" alt="正在处理画面效果的进度条">
                    </figure>
                </li>
            </ol>

            <h3>调整缩放效果</h3>
            <p>点软件左边的“设置”，进“特效和缩放”页：</p>
            <ul class="bullets">
                <li><strong>缩放倍数</strong>：1.2x、1.5x、1.8x、2.0x，数字越大放得越大。</li>
                <li><strong>镜头移动时加运动模糊</strong>：打开后过渡更自然，处理会慢一些。</li>
                <li><strong>打字时加成放大</strong>：打字时画面保持放大，并且再放大 1.2 倍。</li>
            </ul>
            <p>改完点“保存并关闭”。</p>
            <figure class="shot shot--flat tutorial-shot">
                <img src="${rc.contextPath}/theme/img/jiaocheng-7-suofang-shezhi.png" alt="设置里的特效和缩放页">
            </figure>
            <div class="tip">
                <i class="icon icon-info"></i>
                <p>小技巧：每点一下稍微停一停，镜头会更从容。连着点几处时，镜头会保持放大、直接移过去，不会来回缩放。</p>
            </div>
        </section>

        <section class="tutorial-section" id="shubiao">
            <h2>换鼠标样式</h2>
            <p class="tutorial-intro">点软件左边的“设置”，进“鼠标样式”页：</p>
            <ul class="bullets">
                <li><strong>选择样式</strong>：点一个喜欢的样式。选“系统原样”就是不换。</li>
                <li><strong>鼠标大小</strong>：从 1.0x 到 5.0x。</li>
                <li><strong>平滑移动</strong>：抹掉手抖，鼠标走得更顺。</li>
                <li><strong>点击时缩一下</strong>：点击的瞬间鼠标会缩一下，看得出点了哪里。</li>
                <li><strong>鼠标不动时自动隐藏</strong>：停 2 秒后淡出，一动就出现。</li>
                <li><strong>点击效果</strong>：无、波纹、回声、聚光、爆点，还可以选颜色和大小。</li>
            </ul>
            <p>改完点“保存并关闭”。</p>
            <figure class="shot shot--flat tutorial-shot">
                <img src="${rc.contextPath}/theme/img/jiaocheng-8-shubiao.png" alt="设置里的鼠标样式页">
            </figure>
        </section>

        <section class="tutorial-section" id="shexiangtou">
            <h2>开摄像头</h2>
            <p class="tutorial-intro">在主界面的“录制设置”里，打开“摄像头”开关。之后录的视频，角落里就会有你的画面。</p>
            <p>想调位置和大小：点软件左边的“设置”，进“摄像头”页，可以选用哪个摄像头、放在哪个角、多大、圆形还是方形。改完点“保存并关闭”。</p>
            <figure class="shot shot--flat tutorial-shot">
                <img src="${rc.contextPath}/theme/img/jiaocheng-9-shexiangtou.png" alt="设置里的摄像头页">
            </figure>
        </section>

        <section class="tutorial-section" id="kuaijiejian">
            <h2>快捷键</h2>
            <p class="tutorial-intro">不用切回软件窗口，按键盘就能控制录制。软件在后台或最小化时也能用。</p>
            <table class="key-table">
                <thead>
                    <tr>
                        <th>按键</th>
                        <th>作用</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td><kbd>F9</kbd></td>
                        <td>开始 / 停止录制</td>
                    </tr>
                    <tr>
                        <td><kbd>F10</kbd></td>
                        <td>暂停 / 继续录制</td>
                    </tr>
                </tbody>
            </table>

            <h3>换成别的键</h3>
            <p>点软件左边的“设置”，进“快捷键”页。点一下右边的按钮，再按下想用的键，然后点“保存并关闭”。</p>
            <ul class="bullets">
                <li>可以用 F1~F24，或者 Ctrl / Alt / Shift / Win 加字母、数字，比如 Ctrl+Shift+R。</li>
                <li>设成快捷键的按键，在其他软件里会按不出来；有冲突就换成 Ctrl+F9 这类组合键。</li>
            </ul>
            <figure class="shot shot--flat tutorial-shot">
                <img src="${rc.contextPath}/theme/img/jiaocheng-10-kuaijiejian.png" alt="设置里的快捷键页">
            </figure>
        </section>

        <section class="tutorial-section" id="dongtu">
            <h2>导出动图</h2>
            <p class="tutorial-intro">想把一小段操作发到聊天软件或文档里，存成 GIF 动图最方便。</p>
            <ol class="tutorial-steps">
                <li>
                    <h3>打开视频设置</h3>
                    <p>点软件左边的“设置”，进“视频”页。</p>
                </li>
                <li>
                    <h3>把格式改成动图</h3>
                    <p>把“格式”改成“GIF 动图 (无声音)”，点“保存并关闭”。</p>
                    <figure class="shot shot--flat tutorial-shot">
                        <img src="${rc.contextPath}/theme/img/jiaocheng-11-dongtu.png" alt="在视频设置里把格式改成 GIF 动图">
                    </figure>
                </li>
                <li>
                    <h3>照常录制</h3>
                    <p>之后录的内容会直接存成 .gif 文件。想录回视频，把格式改回 MP4 就行。</p>
                </li>
            </ol>
            <div class="tip">
                <i class="icon icon-info"></i>
                <p>动图没有声音，录完要等一会儿转换。画面会缩小到最宽 960 像素、每秒 15 帧，适合录几秒到十几秒的短操作。</p>
            </div>
        </section>

        <section class="tutorial-section" id="wenti">
            <h2>常见问题</h2>
            <div class="faq">
                <details>
                    <summary>录完为什么要等一会儿？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>开了点击缩放、换了鼠标样式、开了摄像头，或者选了存成动图时，软件要在录完以后把这些效果加工进视频，这时会出现“正在处理画面效果…”的进度条。录得越长，等得越久。</p>
                        <p>想录完马上拿到视频：关掉点击缩放和摄像头，鼠标样式选“系统原样”，格式不选 GIF 动图。</p>
                    </div>
                </details>
                <details>
                    <summary>录好的视频保存在哪里？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>默认保存在桌面，文件名是 1-recording.mp4、2-recording.mp4 这样依次编号。录完点“打开文件夹”可以直接找到。</p>
                        <p>想换位置：点软件左边的“设置”，在“通用”页里改“默认保存位置”。</p>
                    </div>
                </details>
                <details>
                    <summary>按了快捷键没反应？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>多半是这个键被别的软件占用了。打开软件时如果提示“快捷键不可用”，到“设置”的“快捷键”页里换一个键就行。</p>
                        <p>另外，软件里开着设置窗口或者提示窗口的时候，快捷键暂时不响应，关掉窗口就好了。</p>
                    </div>
                </details>
                <details>
                    <summary>录出来的视频没有声音？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>先看主界面“录制设置”里的“系统声音”和“麦克风”开关有没有打开；再到“设置”的“音频”页里，看音量是不是调到了 0、麦克风设备有没有选对。</p>
                        <p>另外，存成 GIF 动图是没有声音的。</p>
                    </div>
                </details>
                <details>
                    <summary>支持哪些系统？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>Windows 10 和 Windows 11，64 位。目前没有 Mac 版和手机版。</p>
                    </div>
                </details>
                <details>
                    <summary>有问题或建议，去哪里说？<i class="icon icon-chevron-down"></i></summary>
                    <div class="faq-answer">
                        <p>
                            <#if layout.githubUrl?has_content>
                            可以到 <a href="${layout.githubUrl}/issues" target="_blank" rel="noopener">GitHub</a> 上提出来，也可以直接联系我们：123456，微信号：未知。
                            <#else>
                            可以直接联系我们：123456，微信号：未知。
                            </#if>
                        </p>
                    </div>
                </details>
            </div>
        </section>

    </div>
</div>
</@layout.page>
