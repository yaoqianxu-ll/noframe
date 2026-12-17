package com.noframe.file.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 文件引用检查：删除文件前确认没有被业务数据引用。
 */
@Mapper
public interface FileReferenceMapper {

    @Select("""
            SELECT
              (SELECT COUNT(*) FROM blog_article WHERE cover = #{url} OR content LIKE CONCAT('%', #{url}, '%'))
            + (SELECT COUNT(*) FROM blog_project WHERE cover = #{url} OR content LIKE CONCAT('%', #{url}, '%'))
            + (SELECT COUNT(*) FROM blog_lab WHERE cover = #{url} OR content LIKE CONCAT('%', #{url}, '%'))
            + (SELECT COUNT(*) FROM blog_note WHERE content LIKE CONCAT('%', #{url}, '%'))
            + (SELECT COUNT(*) FROM sys_banner WHERE image_url = #{url} OR mobile_image_url = #{url})
            + (SELECT COUNT(*) FROM sys_site_config WHERE config_value = #{url} OR config_value LIKE CONCAT('%', #{url}, '%'))
            + (SELECT COUNT(*) FROM sys_user WHERE avatar = #{url} OR pending_avatar = #{url})
            """)
    long countReferences(@Param("url") String url);
}
