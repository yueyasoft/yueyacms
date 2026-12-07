<#-- 安装教程（单页栏目）：不发内容，整页写在这里。category 是当前栏目 -->
<#import "layout.ftlh" as layout>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">INSTALL</p>
        <h1>安装教程</h1>
        <p>五步跑起来：装好环境、建数据库、填设置、启动、登录后台。</p>
    </div>
</section>

<div class="container">
    <ol class="steps">
        <li class="step">
            <span class="step-no">01</span>
            <div class="step-body">
                <h2>装好 Java 和 MySQL</h2>
                <p>电脑或服务器上要有 Java 17（或更高版本）和 MySQL 8。已经有的话跳过这一步。</p>
            </div>
        </li>
        <li class="step">
            <span class="step-no">02</span>
            <div class="step-body">
                <h2>自己建一个空数据库</h2>
                <p>在 MySQL 里新建一个数据库，名字随意，例如 cms，字符集选 utf8mb4。程序不会替你建数据库，只会在你建好的数据库里自动建表。</p>
                <pre class="code-block">CREATE DATABASE cms CHARACTER SET utf8mb4;</pre>
            </div>
        </li>
        <li class="step">
            <span class="step-no">03</span>
            <div class="step-body">
                <h2>填数据库设置</h2>
                <p>把下载的安装包解压，用记事本打开里面的 config\application.yml，填上数据库的地址、账号、密码，保存。</p>
                <pre class="code-block">spring:
  datasource:
    url: jdbc:mysql://localhost:3306/cms?characterEncoding=UTF-8&amp;serverTimezone=Asia/Shanghai
    username: 你的数据库账号
    password: 你的数据库密码</pre>
            </div>
        </li>
        <li class="step">
            <span class="step-no">04</span>
            <div class="step-body">
                <h2>启动</h2>
                <p>双击 启动.bat，出现的黑色窗口不要关，关了网站就停了。第一次启动会自动把表建好。</p>
                <p class="step-tip">启动失败常见的三个原因：数据库账号密码填错了、MySQL 没有启动、80 端口被别的程序占着。</p>
            </div>
        </li>
        <li class="step">
            <span class="step-no">05</span>
            <div class="step-body">
                <h2>登录后台</h2>
                <p>浏览器打开 http://localhost/admin ，用管理员账号 admin、密码 admin 登录。登录以后请马上到「用户管理」把密码改掉。</p>
            </div>
        </li>
    </ol>

    <section class="changelog">
        <h2>装好以后做什么</h2>
        <div class="changelog-item">
            <span class="changelog-version">填域名</span>
            <div>
                <p>到「站点管理」给站点填上域名。以后用这个域名打开后台，管的就是这个站点。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">建栏目</span>
            <div>
                <p>到「栏目管理」新建栏目，选好栏目类型。也可以直接导入一个模板包，栏目和模板一次到位。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">发内容</span>
            <div>
                <p>在左边「内容管理」下面点栏目发内容。发布的内容才会出现在网站上。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">生成页面</span>
            <div>
                <p>到「生成静态」把首页、栏目、内容各生成一次，网站就能打开了。</p>
            </div>
        </div>
        <div class="changelog-item">
            <span class="changelog-version">开 https</span>
            <div>
                <p>到「站点管理」给站点传上证书和私钥，就能用 https 打开。</p>
            </div>
        </div>
    </section>
</div>

<@layout.cta title="还没下载？" text="永久免费，下载下来就是完整的。" />
</@layout.page>
