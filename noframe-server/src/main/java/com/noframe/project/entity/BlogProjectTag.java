package com.noframe.project.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 作品-标签关联。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_project_tag")
public class BlogProjectTag extends BaseEntity {

    private Long projectId;

    private Long tagId;
}
