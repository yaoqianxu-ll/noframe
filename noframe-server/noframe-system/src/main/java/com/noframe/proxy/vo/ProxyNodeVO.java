package com.noframe.proxy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 代理节点 VO。
 */
@Data
@Schema(description = "代理节点")
public class ProxyNodeVO {

    private String name;

    private String type;

    /** 最近测速延迟（毫秒），0 表示未测速或不可用 */
    private Integer delay;

    private Boolean alive;

    /** 是否为 AUTO 策略当前选中的最快节点 */
    private Boolean autoBest;
}
