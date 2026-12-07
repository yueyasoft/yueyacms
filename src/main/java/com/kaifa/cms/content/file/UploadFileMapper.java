package com.kaifa.cms.content.file;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 上传记录的数据库读写。记录放在每个站点自己的附件表里，参数 files 就是这张表，必须从 SiteTables 拿。
 */
@Mapper
public interface UploadFileMapper {

    /**
     * 查附件时固定带出的内容：附件本身、上传人账号、有几条内容在用它。
     * "在用"指的是当了内容的缩略图、插在带排版的正文里、或者填在栏目的图片字段里，
     * 这些在内容保存时都登记在站点自己的图片使用表里。参数 usage 就是这张表，必须从 SiteTables 拿。
     */
    String SELECT_WITH_USAGE = "SELECT f.id, f.original_name, f.path, f.file_type, f.file_size,"
            + " f.uploaded_by, f.created_at, u.username AS uploader_name,"
            + " (SELECT COUNT(*) FROM `${usage}` g WHERE g.path = f.path) AS used_count"
            + " FROM `${files}` f LEFT JOIN sys_user u ON u.id = f.uploaded_by";

    @Select("SELECT COUNT(*) FROM `${files}`")
    long count(@Param("files") String files);

    /** 一页附件，新上传的在前 */
    @Select(SELECT_WITH_USAGE + " ORDER BY f.id DESC LIMIT #{offset}, #{limit}")
    List<UploadFile> findPage(@Param("files") String files, @Param("usage") String usage,
            @Param("offset") int offset, @Param("limit") int limit);

    @Select(SELECT_WITH_USAGE + " WHERE f.id = #{id}")
    UploadFile findById(@Param("files") String files, @Param("usage") String usage, @Param("id") long id);

    @Delete("DELETE FROM `${files}` WHERE id = #{id}")
    int delete(@Param("files") String files, @Param("id") long id);

    @Insert("INSERT INTO `${files}` (original_name, path, file_type, file_size, uploaded_by)"
            + " VALUES (#{file.originalName}, #{file.path}, #{file.fileType}, #{file.fileSize}, #{file.uploadedBy})")
    @Options(useGeneratedKeys = true, keyProperty = "file.id")
    void insert(@Param("files") String files, @Param("file") UploadFile file);
}
