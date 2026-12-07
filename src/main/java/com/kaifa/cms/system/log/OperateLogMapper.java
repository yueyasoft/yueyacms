package com.kaifa.cms.system.log;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 操作日志的数据库读写。日志只增加、只查看，没有修改和删除。
 */
@Mapper
public interface OperateLogMapper {

    @Insert("INSERT INTO log_operate (site_id, user_id, username, module_code, action, detail, ip)"
            + " VALUES (#{siteId}, #{userId}, #{username}, #{moduleCode}, #{action}, #{detail}, #{ip})")
    void insert(OperateLog log);

    @Select("SELECT COUNT(*) FROM log_operate WHERE site_id = #{siteId}")
    long countBySite(@Param("siteId") int siteId);

    /** 一页日志，最近的在前 */
    @Select("SELECT id, site_id, user_id, username, module_code, action, detail, ip, created_at FROM log_operate"
            + " WHERE site_id = #{siteId} ORDER BY id DESC LIMIT #{offset}, #{limit}")
    List<OperateLog> findPage(@Param("siteId") int siteId, @Param("offset") int offset, @Param("limit") int limit);
}
