<#-- 下载（单页栏目）：版本信息、下载按钮、三步安装。下载地址和版本信息在公共外框（layout.ftlh）最上面填 -->
<#import "layout.ftlh" as layout>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="download.css">
<section class="download-hero">
    <div class="container download-hero-inner">
        <div>
            <h1>下载${site.name}</h1>
            <p class="download-lead">永久免费。安装包已做数字签名，下载后双击安装就能用。</p>

            <dl class="download-meta">
                <div>
                    <dt>当前版本</dt>
                    <dd>${layout.version}</dd>
                </div>
                <div>
                    <dt>更新日期</dt>
                    <dd>${layout.releaseDate}</dd>
                </div>
                <div>
                    <dt>文件大小</dt>
                    <dd>${layout.fileSize}</dd>
                </div>
                <div>
                    <dt>适用系统</dt>
                    <dd>${layout.system}</dd>
                </div>
            </dl>

            <#if layout.downloadUrl?has_content>
            <a class="btn btn-primary btn-lg" href="${layout.downloadUrl}">
                <i class="icon icon-download"></i>
                下载安装包
            </a>
            <#else>
            <span class="btn btn-primary btn-lg btn-off">
                <i class="icon icon-download"></i>
                安装包即将发布
            </span>
            </#if>

            <p class="download-note">有 NVIDIA、Intel、AMD 显卡时自动用显卡加速，没有也能正常录。</p>
            <p class="download-note">
                <a class="link-arrow" href="${rc.contextPath}${urls.category("gengxin")}">这一版更新了什么<i class="icon icon-arrow-right"></i></a>
            </p>
        </div>

        <figure class="shot">
            <img src="${rc.contextPath}/theme/img/jietu-zhujiemian.png" alt="主界面">
        </figure>
    </div>
</section>

<section class="section">
    <div class="container">
        <div class="section-head">
            <h2>三步装好</h2>
        </div>
        <ol class="grid-3">
            <li class="card">
                <span class="step-num">1</span>
                <h3>下载安装包</h3>
                <p>点上面的“下载安装包”按钮，把文件保存到电脑上。</p>
            </li>
            <li class="card">
                <span class="step-num">2</span>
                <h3>双击安装</h3>
                <p>双击下载好的安装包，按提示一步步完成安装。</p>
            </li>
            <li class="card">
                <span class="step-num">3</span>
                <h3>开始录屏</h3>
                <p>打开${site.name}，点“开始录制”，就可以录第一段视频了。</p>
            </li>
        </ol>
        <p class="section-foot">
            <a class="link-arrow" href="${rc.contextPath}${urls.category("tutorial")}">第一次用？看看使用教程<i class="icon icon-arrow-right"></i></a>
        </p>
    </div>
</section>
</@layout.page>
