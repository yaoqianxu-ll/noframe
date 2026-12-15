package com.noframe.proxy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 代理流量统计。
 */
@Data
@Schema(description = "代理流量统计")
public class ProxyTrafficVO {

    private Long downloadTotal;

    private Long uploadTotal;

    /** 下行速率（字节/秒） */
    private Long downloadRate;

    /** 上行速率（字节/秒） */
    private Long uploadRate;

    private Integer activeConnections;

    private List<ConnectionVO> connections;

    @Data
    public static class ConnectionVO {

        private String host;

        private String destinationIP;

        private Integer destinationPort;

        private String network;

        private String type;

        private String rule;

        private String chains;

        private Long upload;

        private Long download;
    }
}
