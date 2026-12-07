<#-- 标签调用（单页栏目）：讲模板里怎么用 contentList 取内容。不发内容，整页写在这里。category 是当前栏目。
     页面里的示例代码本身就是模板写法，整段用 noparse 包着，生成时原样输出，不会被当成真的标签执行。
     左边目录的样式、代码块的"复制"按钮在样式文件夹的 docs.css、docs.js 里 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id css="docs.css" js="docs.js">
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">TEMPLATE TAGS</p>
        <h1>标签调用</h1>
        <p>在模板里用一个 contentList 标签，就能取出最新、热门、推荐、置顶、相关文章，也能跨栏目取。</p>
    </div>
</section>

<div class="container doc">
    <nav class="doc-toc" aria-label="目录">
        <p class="doc-toc-title">目录</p>
        <a href="#basic">基本写法</a>
        <a href="#params">全部条件</a>
        <a href="#order">最新、热门、随机</a>
        <a href="#cross">跨栏目调用</a>
        <a href="#current">本栏目</a>
        <a href="#related">相关文章</a>
        <a href="#flags">推荐、置顶、头条</a>
        <a href="#cover">带图的</a>
        <a href="#tag">按标签调用</a>
        <a href="#empty">没有内容时</a>
        <a href="#item">每条能用什么</a>
        <a href="#extra">内容页现成小块</a>
        <a href="#notes">要知道的几点</a>
    </nav>

    <article class="doc-body">
<#noparse>
        <section class="doc-section" id="basic">
            <h2>基本写法</h2>
            <p>在任何前台模板里（首页、栏目列表、内容页、标签页、单页、页头、底部、自己建的公用模板），都可以用 <code>contentList</code> 取一批已发布的内容出来显示。</p>
            <pre class="doc-code">&lt;@contentList category="xinwen" order="latest" count=10 ; items&gt;
&lt;ul&gt;
    &lt;#list items as item&gt;
    &lt;li&gt;&lt;a href="${rc.contextPath}${urls.content(item)}"&gt;${item.title}&lt;/a&gt;&lt;/li&gt;
    &lt;/#list&gt;
&lt;/ul&gt;
&lt;/@contentList&gt;</pre>
            <ul class="doc-list">
                <li>分号后面的 <code>items</code> 是取到的内容，名字可以自己起，必须写一个。</li>
                <li>条件都可以不写，不写就用默认值。</li>
                <li>带引号的是文字（<code>category="xinwen"</code>），数字和 true/false 不带引号（<code>count=10</code>、<code>top=true</code>）。</li>
                <li>写了不认识的条件，页面会报错并告诉你能写哪些。</li>
            </ul>
        </section>

        <section class="doc-section" id="params">
            <h2>全部条件</h2>
            <div class="doc-table-wrap">
                <table class="doc-table">
                    <thead>
                        <tr><th>条件</th><th>作用</th><th>可以写的值</th><th>不写时</th></tr>
                    </thead>
                    <tbody>
                        <tr><td><code>category</code></td><td>从哪些栏目取</td><td><code>current</code> 当前栏目；<code>all</code> 全部栏目；<code>others</code> 除当前栏目以外的；栏目英文代号，多个用逗号隔开，如 <code>"xinwen,chanpin"</code></td><td>栏目页、内容页上是当前栏目；首页、标签页上是全部栏目</td></tr>
                        <tr><td><code>order</code></td><td>排法</td><td><code>latest</code> 最新；<code>hot</code> 浏览量最多；<code>random</code> 随机</td><td><code>latest</code></td></tr>
                        <tr><td><code>count</code></td><td>取多少条</td><td>1 到 100</td><td>10</td></tr>
                        <tr><td><code>sameTags</code></td><td>只要和当前这条内容有相同标签的（相关文章）</td><td><code>true</code></td><td>不按标签找</td></tr>
                        <tr><td><code>tag</code></td><td>只要打了这个标签的</td><td>标签名称，多个用逗号隔开，如 <code>"教程,更新"</code></td><td>不按标签找</td></tr>
                        <tr><td><code>top</code></td><td>只要置顶的</td><td><code>true</code></td><td>不限</td></tr>
                        <tr><td><code>recommend</code></td><td>只要推荐的</td><td><code>true</code></td><td>不限</td></tr>
                        <tr><td><code>headline</code></td><td>只要头条的</td><td><code>true</code></td><td>不限</td></tr>
                        <tr><td><code>coverOnly</code></td><td>只要有缩略图的</td><td><code>true</code></td><td>不限</td></tr>
                        <tr><td><code>excludeCurrent</code></td><td>要不要排除正在看的这条内容</td><td><code>false</code> 表示不排除</td><td>排除（只在内容页上有意义）</td></tr>
                    </tbody>
                </table>
            </div>
            <ul class="doc-list">
                <li><code>top</code>、<code>recommend</code>、<code>headline</code>、<code>coverOnly</code> 同时写，是"都要满足"。</li>
                <li><code>tag</code> 写多个标签，是"打了其中任意一个就算"；<code>sameTags</code> 和 <code>tag</code> 一起写也是这样合在一起算。</li>
                <li><code>current</code>、<code>others</code> 只能用在栏目页和内容页上（首页、标签页没有当前栏目，写了会报错）。</li>
                <li><code>sameTags</code> 只能用在内容页上。</li>
            </ul>
        </section>

        <section class="doc-section" id="order">
            <h2>最新、热门、随机</h2>
            <p>下面每段只写了取内容的那一行，中间照"基本写法"里那样用 <code>&lt;#list items as item&gt;</code> 显示。</p>
            <h3>某个栏目的最新</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen" order="latest" count=8 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>某个栏目的热门（浏览量最多）</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen" order="hot" count=8 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>某个栏目的随机</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen" order="random" count=8 ; items&gt; ... &lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="cross">
            <h2>跨栏目调用</h2>
            <h3>几个栏目合在一起取</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen,chanpin" order="latest" count=10 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>全站最新 / 全站热门 / 全站随机</h3>
            <pre class="doc-code">&lt;@contentList category="all" order="latest" count=10 ; items&gt; ... &lt;/@contentList&gt;
&lt;@contentList category="all" order="hot" count=10 ; items&gt; ... &lt;/@contentList&gt;
&lt;@contentList category="all" order="random" count=10 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>除了本栏目以外的最新（栏目页、内容页上用）</h3>
            <pre class="doc-code">&lt;@contentList category="others" order="latest" count=10 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <p class="doc-note">一次从几个栏目取时，每条带的是它自己那个栏目的字段。</p>
        </section>

        <section class="doc-section" id="current">
            <h2>本栏目</h2>
            <h3>本栏目最新 / 本栏目热门（栏目页、内容页上用）</h3>
            <pre class="doc-code">&lt;@contentList category="current" order="latest" count=10 ; items&gt; ... &lt;/@contentList&gt;
&lt;@contentList category="current" order="hot" count=10 ; items&gt; ... &lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="related">
            <h2>相关文章</h2>
            <p>内容页上用：取和这条内容有相同标签的。</p>
            <pre class="doc-code">&lt;#-- 全站范围找相关 --&gt;
&lt;@contentList category="all" sameTags=true count=6 ; items&gt; ... &lt;/@contentList&gt;
&lt;#-- 只在本栏目里找相关 --&gt;
&lt;@contentList category="current" sameTags=true count=6 ; items&gt; ... &lt;/@contentList&gt;
&lt;#-- 相关的里面按热门排 --&gt;
&lt;@contentList category="all" sameTags=true order="hot" count=6 ; items&gt; ... &lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="flags">
            <h2>推荐、置顶、头条</h2>
            <h3>置顶</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen" top=true count=5 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>推荐</h3>
            <pre class="doc-code">&lt;@contentList category="xinwen" recommend=true count=5 ; items&gt; ... &lt;/@contentList&gt;
&lt;#-- 全站推荐 --&gt;
&lt;@contentList category="all" recommend=true count=5 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>头条</h3>
            <pre class="doc-code">&lt;@contentList category="all" headline=true count=1 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <h3>推荐并且带图的</h3>
            <pre class="doc-code">&lt;@contentList category="all" recommend=true coverOnly=true count=4 ; items&gt; ... &lt;/@contentList&gt;</pre>
            <p class="doc-note">置顶不会自动排在前面：<code>order="latest"</code> 只按发布时间排。想把置顶的放在最上面，先用 <code>top=true</code> 取一段，下面再取一段最新的。</p>
        </section>

        <section class="doc-section" id="cover">
            <h2>带图的</h2>
            <p>做图片列表、轮播图用，只取有缩略图的。</p>
            <pre class="doc-code">&lt;@contentList category="xinwen" coverOnly=true count=4 ; items&gt;
    &lt;#list items as item&gt;
    &lt;a href="${rc.contextPath}${urls.content(item)}"&gt;
        &lt;img src="${rc.contextPath}${item.cover}" alt="${item.title}"&gt;
        &lt;span&gt;${item.title}&lt;/span&gt;
    &lt;/a&gt;
    &lt;/#list&gt;
&lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="tag">
            <h2>按标签调用</h2>
            <pre class="doc-code">&lt;@contentList category="all" tag="教程" count=10 ; items&gt; ... &lt;/@contentList&gt;
&lt;@contentList category="xinwen" tag="教程,更新" order="hot" count=10 ; items&gt; ... &lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="empty">
            <h2>没有内容时</h2>
            <p>一条都没取到时显示一句话：</p>
            <pre class="doc-code">&lt;@contentList category="xinwen" count=5 ; items&gt;
    &lt;#if items?size == 0&gt;
    &lt;p&gt;还没有内容&lt;/p&gt;
    &lt;#else&gt;
    &lt;#list items as item&gt; ... &lt;/#list&gt;
    &lt;/#if&gt;
&lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="item">
            <h2>每条能用什么</h2>
            <p><code>item</code> 是取到的一条内容：</p>
            <div class="doc-table-wrap">
                <table class="doc-table">
                    <thead>
                        <tr><th>写法</th><th>内容</th></tr>
                    </thead>
                    <tbody>
                        <tr><td><code>${item.title}</code></td><td>标题</td></tr>
                        <tr><td><code>${item.subtitle!}</code></td><td>副标题</td></tr>
                        <tr><td><code>${item.description!}</code></td><td>描述</td></tr>
                        <tr><td><code>${item.keywords!}</code></td><td>关键词</td></tr>
                        <tr><td><code>${item.author!}</code></td><td>作者</td></tr>
                        <tr><td><code>${item.source!}</code>、<code>${item.sourceUrl!}</code></td><td>来源、来源网址</td></tr>
                        <tr><td><code>${item.publishAtText}</code></td><td>发布时间</td></tr>
                        <tr><td><code>${item.views}</code></td><td>浏览量</td></tr>
                        <tr><td><code>${rc.contextPath}${item.cover}</code></td><td>缩略图地址（可能没有，先用 <code>&lt;#if item.cover??&gt;</code> 判断）</td></tr>
                        <tr><td><code>${rc.contextPath}${urls.content(item)}</code></td><td>这条内容的网址</td></tr>
                        <tr><td><code>${item.categoryName}</code></td><td>所在栏目的名称</td></tr>
                        <tr><td><code>${rc.contextPath}${urls.category(item.categoryCode)}</code></td><td>所在栏目的网址</td></tr>
                        <tr><td><code>item.top</code>、<code>item.recommend</code>、<code>item.headline</code></td><td>是不是置顶、推荐、头条，用在 <code>&lt;#if item.top&gt;…&lt;/#if&gt;</code> 里</td></tr>
                        <tr><td><code>${item.fields.字段代号!}</code></td><td>所在栏目自己的字段，例如 <code>${item.fields.price!}</code>、<code>${item.fields.version!}</code></td></tr>
                    </tbody>
                </table>
            </div>
            <ul class="doc-list">
                <li>后面带 <code>!</code> 的是可能没填的，不带 <code>!</code> 没填时页面会报错。</li>
                <li>正文这类带排版的字段要原样输出：<code>${item.fields.body?no_esc}</code>。</li>
            </ul>
        </section>

        <section class="doc-section" id="extra">
            <h2>内容页现成小块</h2>
            <p>内容模板开头写 <code>&lt;#import "/common/content-extra.ftlh" as extra&gt;</code> 以后可以直接用：</p>
            <div class="doc-table-wrap">
                <table class="doc-table">
                    <thead>
                        <tr><th>写法</th><th>显示什么</th></tr>
                    </thead>
                    <tbody>
                        <tr><td><code>&lt;@extra.views content=content /&gt;</code></td><td>浏览量（打开页面会加 1 并显示最新数字）</td></tr>
                        <tr><td><code>&lt;@extra.tags tags=tags /&gt;</code></td><td>这条内容的标签，每个链到标签页</td></tr>
                        <tr><td><code>&lt;@extra.neighbors /&gt;</code></td><td>上一篇、下一篇</td></tr>
                        <tr><td><code>&lt;@extra.related tags=tags /&gt;</code></td><td>三块：相关内容、本栏目最新、随机看看</td></tr>
                        <tr><td><code>&lt;@extra.links title="小标题" items=items /&gt;</code></td><td>把 <code>contentList</code> 取到的内容显示成一组标题链接</td></tr>
                    </tbody>
                </table>
            </div>
            <p>例：用现成的样子显示"热门新闻"</p>
            <pre class="doc-code">&lt;@contentList category="xinwen" order="hot" count=6 ; items&gt;
&lt;@extra.links title="热门新闻" items=items /&gt;
&lt;/@contentList&gt;</pre>
        </section>

        <section class="doc-section" id="notes">
            <h2>要知道的几点</h2>
            <ol class="doc-list">
                <li><b>只取本站的</b>：只能取到本站点里"显示"的栏目的已发布内容，别的站点取不到。</li>
                <li><b>栏目代号写错不报错</b>：写了不存在或者不显示的栏目代号，当作没有内容，页面照常显示。单页栏目没有内容，取出来是空的。</li>
                <li><b>数量不够有多少给多少</b>。</li>
                <li><b>页面是静态文件</b>：取到什么是在"生成页面那一刻"定下来的。<code>random</code> 每次生成换一批，访客刷新不会变；<code>hot</code> 按生成那一刻的浏览量排，浏览量变了要重新生成才更新。</li>
                <li><b>发布后自动更新的范围</b>：发布一篇内容只会自动重新生成这篇、它的上一篇下一篇、首页、所在栏目和相关标签的前 2 页；别的页面上调用的内容，要到「生成静态」把那一类页面重新生成才更新。</li>
                <li><b>内容页上默认不会取到自己</b>：正在看的这条内容自动排除，想包含就加 <code>excludeCurrent=false</code>。</li>
            </ol>
        </section>
</#noparse>
    </article>
</div>

<@layout.cta title="写模板遇到问题？" text="先看后台「模板管理」里自带的模板，照着改最快。" />
</@layout.page>
