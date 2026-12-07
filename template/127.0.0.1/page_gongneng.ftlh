<#-- 功能介绍（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">FEATURES</p>
        <h1>功能介绍</h1>
        <p>从建站点、建栏目、发内容，到生成页面、让搜索引擎收录，一套程序做完。</p>
    </div>
</section>

<section class="feature-blocks">
    <div class="container">

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">01 / 多站点</p>
                <h2>一套程序，管多个网站</h2>
                <p>一个域名就是一个站点。用哪个域名打开后台，管的就是哪个站点，不会串。</p>
                <ul class="checklist">
                    <li>每个站点有自己的栏目、内容、标签、友情链接</li>
                    <li>每个站点的内容存在自己的数据表里，不和别的站点混在一起</li>
                    <li>每个站点有自己的模板文件夹和静态文件夹</li>
                    <li>本站只显示本站的内容，调不到别的站点的</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>站点管理</span><span>3 个站点</span></div>
                    <div class="panel-mock-body">
                        <div class="meter"><b>www.a.com</b><i>已开启 https</i></div>
                        <div class="meter"><b>www.b.com</b><i>已开启 https</i></div>
                        <div class="meter"><b>www.c.com</b><i>http</i></div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">02 / 栏目和内容</p>
                <h2>八种栏目类型，选好就能发内容</h2>
                <p>建栏目时选一种类型，这种类型要填的项目自动备好，不用自己一项一项加。</p>
                <ul class="checklist">
                    <li>文章、产品、软件下载、图片集、视频、招聘、案例、单页</li>
                    <li>标题、关键词、描述、副标题、缩略图、标签、作者、来源每个栏目都有</li>
                    <li>正文带排版，图片、附件在后台上传和管理</li>
                    <li>草稿、待审核、已发布分开，发布的内容才出现在网站上</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>栏目类型</span><span>8 种</span></div>
                    <div class="panel-mock-body">
                        <div class="chips">
                            <span>文章</span><span>产品</span><span>软件下载</span><span>图片集</span>
                            <span>视频</span><span>招聘</span><span>案例</span><span>单页</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">03 / 模板</p>
                <h2>模板在后台直接改，写错了不会保存</h2>
                <p>建栏目时选列表模板和内容模板，几个栏目可以共用一套，也可以单独建一套；首页、页头、底部、友情链接、标签页、搜索页、404 页面是全站公用的模板。</p>
                <ul class="checklist">
                    <li>「模板管理」里按类型列出全部模板，能看到每套模板被哪些栏目用着</li>
                    <li>在后台打开就能改，保存前先检查，写错了给出提示</li>
                    <li>用模板标签调用内容：最新、热门、推荐、置顶、相关文章、跨栏目，写法见<a style="text-decoration: underline" href="${rc.contextPath}${urls.category("diaoyong")}">「标签调用」</a></li>
                    <li>样式、图片放在站点自己的样式文件夹里</li>
                    <li>栏目和模板可以导出成一个模板包，导入到新站点直接用</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>home.ftlh</span><span>首页模板</span></div>
                    <div class="panel-mock-body">
                        <pre class="code-mock">&lt;@contentList category="xinwen"
        order="latest" count=5 ; items&gt;
  &lt;#list items as item&gt;
    &lt;a href="..."&gt;${r"${item.title}"}&lt;/a&gt;
  &lt;/#list&gt;
&lt;/@contentList&gt;</pre>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">04 / 生成静态</p>
                <h2>前台页面，全部是静态文件</h2>
                <p>首页、栏目页、内容页、标签页、404 页面都生成成 .html 文件，访客打开的就是文件本身。</p>
                <ul class="checklist">
                    <li>首页、栏目、内容、标签、404、地图，各有各的生成按钮</li>
                    <li>可以只生成某一个栏目</li>
                    <li>生成时能看到进度，哪个页面出错会列出来</li>
                    <li>发布内容时，这条内容的页面自动生成</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>生成内容</span><span>完成</span></div>
                    <div class="panel-mock-body">
                        <div class="chips"><span>/index.html</span><span>/xinwen/</span><span>/xinwen/128.html</span></div>
                        <div class="progress"><span style="width:100%"></span></div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">05 / https</p>
                <h2>自带 https，不用另外装 nginx</h2>
                <p>程序自己就能对外提供访问。在后台给站点传上证书和私钥，这个站点就能用 https 打开。</p>
                <ul class="checklist">
                    <li>每个站点单独传证书，互不影响</li>
                    <li>后台能看到证书哪天到期</li>
                    <li>没传证书的站点照常用 http 访问</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>https 证书</span><span>已开启</span></div>
                    <div class="panel-mock-body">
                        <div class="meter"><b>https://www.a.com</b><i>证书有效</i></div>
                        <div class="meter"><b>证书到期日</b><i>后台可见</i></div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-block">
            <div class="feature-copy">
                <p class="block-label">06 / 访问统计</p>
                <h2>自带访问统计，真人和蜘蛛分开算</h2>
                <p>每个页面生成时自动带上统计脚本，不用另外装统计代码，也不调用别的网站。能运行脚本的算真实访客，不运行脚本的是蜘蛛和爬虫。</p>
                <ul class="checklist">
                    <li>概况、来源、受访页面、地区设备，看最近 30 天的走势</li>
                    <li>蜘蛛单独统计：百度、谷歌、必应这些各来了多少次，爬了哪些页面</li>
                    <li>看着像浏览器、却不运行脚本的，单独列成"疑似爬虫"</li>
                    <li>访问日志每一条都能查，能按 IP、网址筛选</li>
                    <li>IP 地区库放在程序里，在本机查，不用联网</li>
                </ul>
            </div>
            <div class="feature-visual">
                <div class="panel-mock" aria-hidden="true">
                    <div class="panel-mock-top"><span>访问统计</span><span>今天</span></div>
                    <div class="panel-mock-body">
                        <div class="meter"><b>真实访客</b><i>运行了统计脚本</i></div>
                        <div class="meter"><b>蜘蛛</b><i>百度 / 谷歌 / 必应</i></div>
                        <div class="meter"><b>疑似爬虫</b><i>像浏览器，不运行脚本</i></div>
                    </div>
                </div>
            </div>
        </div>

    </div>
</section>

<section class="more-features">
    <div class="container">
        <div class="section-head">
            <div>
                <p class="eyebrow">MORE</p>
                <h2>还有这些</h2>
            </div>
        </div>
        <div class="more-grid">
            <div class="more-item">
                <h3>标签</h3>
                <p>发内容时填标签，每个标签有自己的页面，内容页下面自动列出相关内容。</p>
            </div>
            <div class="more-item">
                <h3>站内搜索</h3>
                <p>按标题搜索，标题里包含搜的词就能找到。搜索框可以放在任何模板里。</p>
            </div>
            <div class="more-item">
                <h3>网站地图和 robots</h3>
                <p>后台点一下生成。地图放在单独的文件夹里，每个文件最多 5 万条网址，robots 文件里自动写好地图地址。</p>
            </div>
            <div class="more-item">
                <h3>友情链接</h3>
                <p>每个站点管自己的友情链接，显示在首页底部的上面，样子由模板决定。</p>
            </div>
            <div class="more-item">
                <h3>发布接口</h3>
                <p>给采集器用的接口。每个站点一个密钥，只能往自己的站点发内容，和后台发布效果一样。</p>
            </div>
            <div class="more-item">
                <h3>上一篇、下一篇、浏览次数</h3>
                <p>内容页自带上一篇、下一篇和浏览次数，模板里一行就能调出来。</p>
            </div>
            <div class="more-item">
                <h3>用户和角色</h3>
                <p>后台可以加多个用户，不同角色看到不同的菜单。</p>
            </div>
            <div class="more-item">
                <h3>内容审核</h3>
                <p>可以给某个角色设成"发布要审核"，审核通过才出现在网站上，没审核的不会生成页面。</p>
            </div>
            <div class="more-item">
                <h3>回收站</h3>
                <p>删掉的内容先进回收站，能恢复，也能彻底删除。所有栏目的回收站在一个页面里看。</p>
            </div>
            <div class="more-item">
                <h3>内容移动</h3>
                <p>内容可以从一个栏目移到另一个同类型的栏目，标签和附件跟着一起走。</p>
            </div>
            <div class="more-item">
                <h3>操作日志</h3>
                <p>谁在什么时候做了什么，后台都有记录可查。</p>
            </div>
            <div class="more-item">
                <h3>附件管理</h3>
                <p>上传的图片和文件集中管理，哪个文件被哪条内容用着能查到。</p>
            </div>
        </div>
    </div>
</section>

<@layout.cta title="看完了，装一套试试。" text="永久免费，下载下来就是完整的。" />
</@layout.page>
