package com.kaifa.cms.system.site;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.field.TableSchema;
import com.kaifa.cms.front.SiteAssets;
import com.kaifa.cms.front.StaticStore;
import com.kaifa.cms.system.https.CertStore;
import com.kaifa.cms.system.https.HttpsServer;
import com.kaifa.cms.template.SiteTemplateStore;

/**
 * 站点的业务规则：新增（必须填域名）、修改、删除。
 * 一个站点只有一个域名，填好以后不能改；这个站点的数据表、模板文件都以域名开头，静态文件夹以域名命名。
 * 每个站点另有自己的几张表（标签、标签关系、附件、图片使用、友情链接），新增站点时建好，删除站点时一起删。
 * 还没有域名的默认站点在第一次进后台时补填一次，补填时它的表、模板文件、静态文件夹会跟着改成域名。
 */
@Service
public class SiteService {

    private static final int NAME_MAX_LENGTH = 100;
    private static final int TITLE_MAX_LENGTH = 200;
    private static final int KEYWORDS_MAX_LENGTH = 300;
    private static final int DESCRIPTION_MAX_LENGTH = 500;
    /** 域名留短一些：它还要接上栏目英文代号当数据表的名字，表名最长 64 个字符 */
    private static final int DOMAIN_MAX_LENGTH = 50;
    /** 域名的每一段：字母或数字开头结尾，中间可以有短横线；段和段之间用点隔开 */
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)*");
    /** 发布接口的密钥用多少个随机字节（写出来是它两倍长的一串字母数字） */
    private static final int API_KEY_BYTES = 24;
    private static final String MISSING_MESSAGE = "站点不存在，可能已被删除";
    private static final String DOMAIN_USED_MESSAGE = "这个域名已经是别的站点的了";

    private final SiteMapper siteMapper;
    private final CategoryService categoryService;
    private final SiteTemplateStore templateStore;
    private final StaticStore staticStore;
    private final SiteAssets siteAssets;
    private final TableSchema schema;
    private final CertStore certStore;
    private final HttpsServer httpsServer;
    private final SiteCache siteCache;

    public SiteService(SiteMapper siteMapper, CategoryService categoryService, SiteTemplateStore templateStore,
            StaticStore staticStore, SiteAssets siteAssets, TableSchema schema, CertStore certStore,
            HttpsServer httpsServer, SiteCache siteCache) {
        this.siteCache = siteCache;
        this.certStore = certStore;
        this.httpsServer = httpsServer;
        this.schema = schema;
        this.siteMapper = siteMapper;
        this.categoryService = categoryService;
        this.templateStore = templateStore;
        this.staticStore = staticStore;
        this.siteAssets = siteAssets;
    }

    /** 全部站点，连同各自的栏目数 */
    public List<Site> list() {
        return siteMapper.findAll();
    }

    /** 全部站点的编号、名称、域名、是否启用。每次打开后台页面都要用，所以只取这几样 */
    public List<Site> listBrief() {
        return siteMapper.findBrief();
    }

    /** 取一个站点；没有返回 null */
    public Site find(int siteId) {
        return siteMapper.findById(siteId);
    }

    /** 前台用：取一个启用中的站点；不存在或已停用返回 null */
    public Site findEnabled(int siteId) {
        Site site = siteMapper.findById(siteId);
        return site != null && site.isEnabled() ? site : null;
    }

    /** 站点公共的某种模板的文件名。kind 是 SiteTemplateStore.SITE_KINDS 里的一个。文件不在了就报错 */
    public String templateFile(Site site, String kind) {
        String file = templateStore.siteFile(site.getPrefix(), kind);
        if (!templateStore.exists(file)) {
            throw new BusinessException("模板文件不存在：" + file);
        }
        return file;
    }

    /**
     * 新增或修改站点，site 里没有编号就是新增。
     * 新增时域名必填。修改时：已经有域名的站点，表单里的域名不起作用；还没有域名的老站点必须补填。
     */
    public void save(Site site) {
        String name = TextInput.trimToNull(site.getName());
        if (name == null) {
            throw new BusinessException("请填写站点名称");
        }
        site.setName(name);
        site.setTitle(TextInput.trimToNull(site.getTitle()));
        site.setKeywords(TextInput.trimToNull(site.getKeywords()));
        site.setDescription(TextInput.trimToNull(site.getDescription()));
        TextInput.checkLength("站点名称", name, NAME_MAX_LENGTH);
        TextInput.checkLength("首页标题", site.getTitle(), TITLE_MAX_LENGTH);
        TextInput.checkLength("搜索关键词", site.getKeywords(), KEYWORDS_MAX_LENGTH);
        TextInput.checkLength("站点简介", site.getDescription(), DESCRIPTION_MAX_LENGTH);
        try {
            if (site.getId() == null) {
                create(site);
                return;
            }
            Site existing = siteMapper.findById(site.getId());
            if (existing == null) {
                throw new BusinessException(MISSING_MESSAGE);
            }
            if (existing.getDomain() == null) {
                fillDomain(existing, checkedDomain(site.getDomain(), existing.getId()));
            }
            siteMapper.update(site);
            site.setDomain(siteMapper.findById(site.getId()).getDomain());
        } finally {
            // 中途出错也清：前面几步可能已经改了数据库
            siteCache.clear();
        }
    }

    /**
     * 删除站点。它的模板文件夹、静态文件夹（生成的页面、上传的图片和附件、样式都在里面）、
     * 自己的几张表（标签、附件登记这些都在里面）、https 证书一起删。
     * 还有栏目的、系统里最后一个的都不允许删。
     */
    public Site delete(int siteId) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (siteMapper.count() <= 1) {
            throw new BusinessException("系统里至少要留一个站点");
        }
        if (site.isDefaultSite()) {
            throw new BusinessException("默认站点不能删。要删的话，先把别的站点设成默认站点");
        }
        if (siteMapper.countCategories(siteId) > 0) {
            throw new BusinessException("这个站点下还有栏目，请先切换到这个站点把栏目删掉");
        }
        siteMapper.delete(siteId);
        siteCache.clear();
        schema.dropSiteTables(site.getPrefix());
        templateStore.deleteSite(site.getPrefix());
        staticStore.deleteSite(site.getPrefix());
        if (certStore.exists(site.getDomain())) {
            certStore.delete(site.getDomain());
            httpsServer.certificateDeleted();
        }
        return site;
    }

    /** 设成默认站点：没被别的站点填过的域名和 IP 都打开它。默认站点只有一个，原来的那个不再是默认 */
    public Site setDefault(int siteId) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        siteMapper.setDefault(siteId);
        siteCache.clear();
        return site;
    }

    /**
     * 给站点的发布接口换一个新密钥（第一次就是开通），原来的密钥马上作废。enabled 为 false 时关掉发布接口。
     * 返回改完以后的站点。
     */
    public Site setApiKey(int siteId, boolean enabled) {
        Site site = siteMapper.findById(siteId);
        if (site == null) {
            throw new BusinessException(MISSING_MESSAGE);
        }
        if (enabled && site.getDomain() == null) {
            throw new BusinessException("这个站点还没有域名，请先填上域名");
        }
        byte[] random = new byte[API_KEY_BYTES];
        new SecureRandom().nextBytes(random);
        site.setApiKey(enabled ? HexFormat.of().formatHex(random) : null);
        siteMapper.setApiKey(siteId, site.getApiKey());
        return site;
    }

    private void create(Site site) {
        site.setDomain(checkedDomain(site.getDomain(), null));
        try {
            siteMapper.insert(site);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(DOMAIN_USED_MESSAGE);
        }
        schema.createSiteTables(site.getPrefix());
        templateStore.createSiteFiles(site.getPrefix());
        siteAssets.create(site.getPrefix());
    }

    /** 给还没有域名的站点填上域名：先把它的数据表（栏目的、站点自己的）、模板文件、静态文件夹改成域名，最后把域名记上 */
    private void fillDomain(Site existing, String domain) {
        String oldPrefix = existing.getPrefix();
        templateStore.renameSite(oldPrefix, domain);
        // 公用模板这时就准备好，和新增站点时一样
        templateStore.createSiteFiles(domain);
        categoryService.applySitePrefix(existing.getId(), oldPrefix, domain);
        schema.renameSiteTables(oldPrefix, domain);
        staticStore.renameSite(oldPrefix, domain);
        try {
            siteMapper.setDomain(existing.getId(), domain);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(DOMAIN_USED_MESSAGE);
        }
    }

    /**
     * 整理并检查表单里填的域名：去掉前面的 http:// 和后面的端口、路径，转成小写。
     * selfId 是正在填域名的站点自己的编号，新增站点时传 null。
     */
    private String checkedDomain(String input, Integer selfId) {
        String domain = (input == null ? "" : input).trim().toLowerCase(Locale.ROOT)
                .replaceFirst("^[a-z]+://", "")
                .replaceFirst("[/?#].*$", "")
                .replaceFirst(":\\d+$", "");
        if (domain.isEmpty()) {
            throw new BusinessException("请填写域名。域名填好以后不能改");
        }
        if (domain.length() > DOMAIN_MAX_LENGTH || !DOMAIN_PATTERN.matcher(domain).matches()) {
            throw new BusinessException("域名写得不对。只填一个域名本身，例如 www.example.com，最长 "
                    + DOMAIN_MAX_LENGTH + " 个字符");
        }
        if (SitePrefix.looksLikePlaceholder(domain) || SiteTemplateStore.RESERVED_FOLDERS.contains(domain)) {
            throw new BusinessException("域名 " + domain + " 是程序自己留着用的名字，请换一个");
        }
        for (Site other : siteMapper.findBrief()) {
            if (other.getId().equals(selfId) || other.getDomain() == null) {
                continue;
            }
            if (other.getDomain().equals(domain)) {
                throw new BusinessException(DOMAIN_USED_MESSAGE);
            }
            // 数据表名里的点和短横线都会换成下划线，换完以后和别的站点一样的话，两个站点的表会撞名
            if (SitePrefix.forTableName(other.getDomain()).equals(SitePrefix.forTableName(domain))) {
                throw new BusinessException("这个域名和站点「" + other.getName() + "」的域名 " + other.getDomain()
                        + " 太像了（点和短横线在数据表名里都算下划线），两个站点的数据表会撞名，请换一个");
            }
        }
        return domain;
    }
}
