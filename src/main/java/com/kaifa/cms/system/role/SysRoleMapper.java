package com.kaifa.cms.system.role;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 角色以及角色可用菜单的数据库读写。
 * 修改和删除都带着 all_modules = 0 的条件：拥有全部菜单的"超级管理员"角色不允许改动。
 */
@Mapper
public interface SysRoleMapper {

    @Select("SELECT id, name, description, all_modules, need_review FROM sys_role WHERE id = #{id}")
    SysRole findById(@Param("id") int id);

    /** 全部角色，连同每个角色有多少个账号在用 */
    @Select("SELECT r.id, r.name, r.description, r.all_modules, r.need_review, "
            + "(SELECT COUNT(*) FROM sys_user u WHERE u.role_id = r.id) AS user_count "
            + "FROM sys_role r ORDER BY r.id")
    List<SysRole> findAll();

    @Select("SELECT module_code FROM sys_role_module WHERE role_id = #{roleId}")
    List<String> findModuleCodes(@Param("roleId") int roleId);

    /** 除了 excludeId 这个角色以外，还有几个角色叫这个名称 */
    @Select("SELECT COUNT(*) FROM sys_role WHERE name = #{name} AND id <> #{excludeId}")
    int countByName(@Param("name") String name, @Param("excludeId") int excludeId);

    @Select("SELECT COUNT(*) FROM sys_user WHERE role_id = #{roleId}")
    int countUsers(@Param("roleId") int roleId);

    @Insert("INSERT INTO sys_role (name, description, all_modules, need_review)"
            + " VALUES (#{name}, #{description}, 0, #{needReview})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(SysRole role);

    @Update("UPDATE sys_role SET name = #{name}, description = #{description}, need_review = #{needReview}"
            + " WHERE id = #{id} AND all_modules = 0")
    int update(SysRole role);

    @Delete("DELETE FROM sys_role WHERE id = #{id} AND all_modules = 0")
    int delete(@Param("id") int id);

    @Insert("INSERT INTO sys_role_module (role_id, module_code) VALUES (#{roleId}, #{moduleCode})")
    void insertModule(@Param("roleId") int roleId, @Param("moduleCode") String moduleCode);

    @Delete("DELETE FROM sys_role_module WHERE role_id = #{roleId}")
    void deleteModules(@Param("roleId") int roleId);
}
