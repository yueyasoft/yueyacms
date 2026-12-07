<#-- 产品中心（产品栏目）的内容模板，照京东商品页排：
     上面左边是大图和一排小图（产品图集，没传图集就用缩略图），点小图换大图（theme/product.js）；
     右边是名称、价格（有市场价就划掉显示）、品牌型号库存单位、购买和说明书按钮。
     下面是选项卡：详细介绍、规格参数（一行一条"名称：值"，显示成表格）、产品特点，哪项没填就没有那一页。
     category 是所属栏目，content 是这条产品，fieldViews 是逐项的字段，tags 是标签，previous、next 是上一个、下一个。
     字段的名称用栏目里设的（view.field.name），后台改了名字这里跟着变。样式在 theme/product.css -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>

<#-- 大图：有图集用图集，没有就用缩略图 -->
<#assign photos = []>
<#if extra.filled(fieldViews, "gallery")>
<#assign photos = extra.field(fieldViews, "gallery").images>
<#elseif content.cover??>
<#assign photos = [content.cover]>
</#if>

<#-- 下面选项卡里的几页：详细介绍、规格参数、产品特点，没填的不要 -->
<#assign panels = []>
<#list ["detail", "specs", "features"] as code>
<#if extra.filled(fieldViews, code)>
<#assign panels = panels + [extra.field(fieldViews, code)]>
</#if>
</#list>

<@layout.page title=content.title keywords=content.keywords!"" description=content.description!"" activeId=category.id css="product.css" js="product.js">
<@layout.breadcrumb category=category linkCategory=true />
<div class="container pd-detail">
    <div class="pd-top">
        <div class="pd-gallery" data-gallery>
            <div class="pd-gallery-main">
                <#if photos?has_content>
                <img src="${rc.contextPath}${photos[0]}" alt="${content.title}" data-role="main">
                </#if>
            </div>
            <#if photos?size gt 1>
            <div class="pd-gallery-thumbs">
                <#list photos as photo>
                <button type="button" class="pd-thumb<#if photo?is_first> active</#if>" data-src="${rc.contextPath}${photo}">
                    <img src="${rc.contextPath}${photo}" alt="" loading="lazy">
                </button>
                </#list>
            </div>
            </#if>
        </div>

        <div class="pd-info">
            <h1 class="pd-title">${content.title}</h1>
            <#if content.subtitle??>
            <p class="pd-subtitle">${content.subtitle}</p>
            </#if>
            <#if content.fields.price?has_content>
            <div class="pd-price-box">
                <span class="pd-price-label">${extra.field(fieldViews, "price").field.name}</span>
                <span class="pd-price"><small>¥</small>${content.fields.price?string("0.00")}</span>
                <#if content.fields.market_price?has_content>
                <del class="pd-market-price">¥${content.fields.market_price?string("0.00")}</del>
                </#if>
            </div>
            </#if>
            <dl class="pd-brief">
                <#list ["brand", "model", "stock", "unit"] as code>
                <#if extra.filled(fieldViews, code)>
                <#assign view = extra.field(fieldViews, code)>
                <div>
                    <dt>${view.field.name}</dt>
                    <dd>${view.text}</dd>
                </div>
                </#if>
                </#list>
                <div>
                    <dt>浏览</dt>
                    <dd><@extra.views content=content /></dd>
                </div>
            </dl>
            <div class="pd-actions">
                <#if extra.filled(fieldViews, "buy_url")>
                <a class="btn btn-solid" href="${extra.field(fieldViews, "buy_url").text}" target="_blank" rel="nofollow noopener">立即购买</a>
                </#if>
                <#if extra.filled(fieldViews, "manual")>
                <#assign manual = extra.field(fieldViews, "manual")>
                <a class="btn btn-ghost" href="${rc.contextPath}${manual.text}" target="_blank" download>${manual.field.name}</a>
                </#if>
            </div>
            <#-- 联系电话、公司地址：电话在手机上点一下就能拨号（拨号的号码只留数字、加号、短横线） -->
            <#if extra.filled(fieldViews, "contact_phone") || extra.filled(fieldViews, "company_address")>
            <dl class="pd-contact">
                <#if extra.filled(fieldViews, "contact_phone")>
                <#assign phone = extra.field(fieldViews, "contact_phone")>
                <div>
                    <dt>${phone.field.name}</dt>
                    <dd><a href="tel:${phone.text?replace("[^0-9+\\-]", "", "r")}">${phone.text}</a></dd>
                </div>
                </#if>
                <#if extra.filled(fieldViews, "company_address")>
                <#assign address = extra.field(fieldViews, "company_address")>
                <div>
                    <dt>${address.field.name}</dt>
                    <dd>${address.text}</dd>
                </div>
                </#if>
            </dl>
            </#if>
        </div>
    </div>

    <#if panels?has_content>
    <#-- 选项卡：一组单选框管着哪一页显示，不用脚本（样式在 theme/tabs.css） -->
    <div class="tabs">
        <#list panels as panel>
        <input class="tabs-radio" type="radio" name="tabs" id="tab-${panel?counter}"<#if panel?is_first> checked</#if>>
        </#list>
        <div class="tabs-head">
            <#list panels as panel>
            <label for="tab-${panel?counter}">${panel.field.name}</label>
            </#list>
        </div>
        <div class="tabs-body">
            <#list panels as panel>
            <div class="tabs-panel tabs-panel-${panel?counter}">
                <#if panel.field.code == "detail">
                <#-- 带排版的内容，保存和显示前都过滤过危险代码，所以这里原样输出 -->
                <div class="article-body">${panel.text?no_esc}</div>
                <#elseif panel.field.code == "specs">
                <table class="pd-spec-table">
                    <#list panel.text?split("\n") as line>
                    <#assign row = line?trim?replace(":", "：")>
                    <#if row?has_content>
                    <tr>
                        <#if row?contains("：")>
                        <th>${row?keep_before("：")?trim}</th>
                        <td>${row?keep_after("：")?trim}</td>
                        <#else>
                        <td colspan="2">${row}</td>
                        </#if>
                    </tr>
                    </#if>
                    </#list>
                </table>
                <#else>
                <ul class="pd-feature-list">
                    <#list panel.text?split("\n") as line>
                    <#if line?trim?has_content>
                    <li>${line?trim}</li>
                    </#if>
                    </#list>
                </ul>
                </#if>
            </div>
            </#list>
        </div>
    </div>
    </#if>

    <@extra.tags tags=tags />
    <@extra.neighbors />
    <@extra.related tags=tags />
</div>
</@layout.page>
