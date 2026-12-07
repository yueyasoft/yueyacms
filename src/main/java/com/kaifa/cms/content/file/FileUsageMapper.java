package com.kaifa.cms.content.file;

import java.util.Collection;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * "哪条内容用了哪些上传的图片"这份记录的数据库读写，记在每个站点自己的图片使用表里。
 * 参数 usage 是站点的图片使用表，表名是直接拼进语句的，必须从 SiteTables 拿。
 */
@Mapper
public interface FileUsageMapper {

    @Delete("DELETE FROM `${usage}` WHERE category_id = #{categoryId} AND content_id = #{contentId}")
    void deleteByContent(@Param("usage") String usage, @Param("categoryId") int categoryId,
            @Param("contentId") long contentId);

    /** 内容移到了别的栏目：它用图片的记录跟着换成新的栏目和编号 */
    @Update("UPDATE `${usage}` SET category_id = #{toCategoryId}, content_id = #{toContentId}"
            + " WHERE category_id = #{fromCategoryId} AND content_id = #{fromContentId}")
    void move(@Param("usage") String usage, @Param("fromCategoryId") int fromCategoryId,
            @Param("fromContentId") long fromContentId, @Param("toCategoryId") int toCategoryId,
            @Param("toContentId") long toContentId);

    /** 记下一条内容用到的图片。paths 不能是空的 */
    @Insert("<script>INSERT IGNORE INTO `${usage}` (category_id, content_id, path) VALUES"
            + "<foreach collection='paths' item='path' separator=','>(#{categoryId}, #{contentId}, #{path})</foreach>"
            + "</script>")
    void insert(@Param("usage") String usage, @Param("categoryId") int categoryId,
            @Param("contentId") long contentId, @Param("paths") Collection<String> paths);
}
