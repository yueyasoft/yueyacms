package com.kaifa.cms.system.site;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 站点的数据库读写。
 */
@Mapper
public interface SiteMapper {

    String COLUMNS = "id, name, domain, title, keywords, description, enabled, is_default AS default_site, api_key";

    /** 全部站点，连同每个站点有几个栏目 */
    @Select("SELECT s.id, s.name, s.domain, s.title, s.keywords, s.description, s.enabled, s.is_default AS default_site, s.api_key,"
            + " (SELECT COUNT(*) FROM cms_category c WHERE c.site_id = s.id) AS category_count"
            + " FROM sys_site s ORDER BY s.id")
    List<Site> findAll();

    /** 全部站点的编号、名称、域名、是否启用，后台顶部的切换站点用 */
    @Select("SELECT id, name, domain, enabled, is_default AS default_site FROM sys_site ORDER BY id")
    List<Site> findBrief();

    /** 取一个站点，不管启用还是停用 */
    @Select("SELECT " + COLUMNS + " FROM sys_site WHERE id = #{id}")
    Site findById(@Param("id") int id);

    /** 默认站点的编号，没有返回 null。访问的域名或 IP 不是哪个站点填过的，就打开它 */
    @Select("SELECT id FROM sys_site WHERE is_default = 1 LIMIT 1")
    Integer findDefaultId();

    /** 把这个站点设成默认站点，别的站点都不再是默认 */
    @Update("UPDATE sys_site SET is_default = (id = #{id})")
    int setDefault(@Param("id") int id);

    /** 这个域名是哪个站点的，没有返回 null */
    @Select("SELECT id FROM sys_site WHERE domain = #{domain}")
    Integer findSiteIdByDomain(@Param("domain") String domain);

    @Select("SELECT COUNT(*) FROM sys_site")
    int count();

    @Select("SELECT COUNT(*) FROM cms_category WHERE site_id = #{id}")
    int countCategories(@Param("id") int id);

    @Insert("INSERT INTO sys_site (name, domain, title, keywords, description, enabled)"
            + " VALUES (#{name}, #{domain}, #{title}, #{keywords}, #{description}, #{enabled})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Site site);

    /** 修改站点的设置。域名不在这里改 */
    @Update("UPDATE sys_site SET name = #{name}, title = #{title}, keywords = #{keywords},"
            + " description = #{description}, enabled = #{enabled} WHERE id = #{id}")
    int update(Site site);

    /** 给还没有域名的老站点填上域名。已经有域名的站点改不了 */
    @Update("UPDATE sys_site SET domain = #{domain} WHERE id = #{id} AND domain IS NULL")
    int setDomain(@Param("id") int id, @Param("domain") String domain);

    /** 换掉（或者清空）站点发布接口的密钥。apiKey 传 null 就是关掉发布接口 */
    @Update("UPDATE sys_site SET api_key = #{apiKey} WHERE id = #{id}")
    int setApiKey(@Param("id") int id, @Param("apiKey") String apiKey);

    @Delete("DELETE FROM sys_site WHERE id = #{id}")
    int delete(@Param("id") int id);
}
