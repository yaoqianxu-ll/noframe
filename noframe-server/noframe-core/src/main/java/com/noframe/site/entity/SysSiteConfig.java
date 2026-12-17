package com.noframe.site.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 站点配置项。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_site_config")
public class SysSiteConfig extends BaseEntity {

    private String configGroup;

    private String configKey;

    private String configValue;

    private String configType;

    private String description;

    private Integer sort;
}
