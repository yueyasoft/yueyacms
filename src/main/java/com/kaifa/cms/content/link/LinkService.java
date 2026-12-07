package com.kaifa.cms.content.link;

import java.util.List;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.field.SiteTables;

/**
 * 友情链接：每个站点有自己的一批，放在站点自己的表里，只在这个站点的页面上显示。
 */
@Service
public class LinkService {

    private static final int NAME_MAX_LENGTH = 50;
    private static final int URL_MAX_LENGTH = 300;
    /** 一个站点最多放多少条。友情链接是整批显示在首页上的，不会很多 */
    private static final int MAX_LINKS = 200;
    private static final String MISSING = "这条友情链接不存在，可能已被删除";

    private final LinkMapper linkMapper;
    private final SiteTables siteTables;

    public LinkService(LinkMapper linkMapper, SiteTables siteTables) {
        this.linkMapper = linkMapper;
        this.siteTables = siteTables;
    }

    /** 站点的全部友情链接，后台列表用 */
    public List<Link> all(int siteId) {
        return linkMapper.findAll(siteTables.link(siteId));
    }

    /** 站点在网站上显示的友情链接，按排序排好，模板里用 */
    public List<Link> visible(int siteId) {
        return linkMapper.findVisible(siteTables.link(siteId));
    }

    /** 找不到返回 null */
    public Link find(int siteId, long id) {
        return linkMapper.findById(siteTables.link(siteId), id);
    }

    /** 新增（没有编号）或者修改（有编号）一条友情链接 */
    public void save(int siteId, Link link) {
        String table = siteTables.link(siteId);
        String name = TextInput.trimToNull(link.getName());
        String url = TextInput.trimToNull(link.getUrl());
        if (name == null) {
            throw new BusinessException("请填写网站名称");
        }
        TextInput.checkLength("网站名称", name, NAME_MAX_LENGTH);
        if (url == null) {
            throw new BusinessException("请填写网址");
        }
        link.setName(name);
        link.setUrl(TextInput.checkUrl("网址", url, URL_MAX_LENGTH));
        if (link.getId() == null) {
            if (linkMapper.count(table) >= MAX_LINKS) {
                throw new BusinessException("友情链接最多放 " + MAX_LINKS + " 条");
            }
            linkMapper.insert(table, link);
        } else if (linkMapper.findById(table, link.getId()) == null) {
            throw new BusinessException(MISSING);
        } else {
            linkMapper.update(table, link);
        }
    }

    /** 删除一条，返回被删掉的那条 */
    public Link delete(int siteId, long id) {
        String table = siteTables.link(siteId);
        Link link = linkMapper.findById(table, id);
        if (link == null) {
            throw new BusinessException(MISSING);
        }
        linkMapper.delete(table, id);
        return link;
    }
}
