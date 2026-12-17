package com.noframe.proxy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 代理控制台状态。
 */
@Data
@Schema(description = "代理节点状态")
public class ProxyStatusVO {

    private String controllerUrl;

    private String testUrl;

    /** 当前出口选择：AUTO 或具体节点名称 */
    private String current;

    /** AUTO 策略组当前选中的最快节点 */
    private String autoNode;

    private Integer autoDelay;

    private List<ProxyNodeVO> nodes;
}
