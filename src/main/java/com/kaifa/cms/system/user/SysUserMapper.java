package com.kaifa.cms.system.user;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 后台用户的数据库读写。
 */
@Mapper
public interface SysUserMapper {

    @Select("SELECT id, username, password_hash, nickname, role_id, enabled FROM sys_user WHERE username = #{username}")
    SysUser findByUsername(@Param("username") String username);

    @Select("SELECT id, username, password_hash, nickname, role_id, enabled FROM sys_user WHERE id = #{id}")
    SysUser findById(@Param("id") long id);

    /** 全部账号，连同角色名称，不含密码 */
    @Select("SELECT u.id, u.username, u.nickname, u.role_id, u.enabled, u.last_login_at, r.name AS role_name "
            + "FROM sys_user u LEFT JOIN sys_role r ON r.id = u.role_id ORDER BY u.id")
    List<SysUser> findAll();

    @Insert("INSERT INTO sys_user (username, password_hash, nickname, role_id, enabled) "
            + "VALUES (#{username}, #{passwordHash}, #{nickname}, #{roleId}, #{enabled})")
    void insert(SysUser user);

    /** 修改显示名称、角色、是否启用。账号和密码不在这里改 */
    @Update("UPDATE sys_user SET nickname = #{nickname}, role_id = #{roleId}, enabled = #{enabled} WHERE id = #{id}")
    int update(SysUser user);

    @Update("UPDATE sys_user SET password_hash = #{passwordHash} WHERE id = #{id}")
    int updatePassword(@Param("id") long id, @Param("passwordHash") String passwordHash);

    @Update("UPDATE sys_user SET last_login_at = NOW() WHERE id = #{id}")
    void updateLastLoginTime(@Param("id") long id);

    @Delete("DELETE FROM sys_user WHERE id = #{id}")
    int delete(@Param("id") long id);
}
