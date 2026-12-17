package com.noframe.proxy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.proxy.vo.ProxyNodeVO;
import com.noframe.proxy.vo.ProxyStatusVO;
import com.noframe.proxy.vo.ProxyTrafficVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * mihomo 外部控制器 API 封装：节点选择、测速与流量统计。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProxyService {

    private static final String GROUP_PROXY = "PROXY";
    private static final String GROUP_AUTO = "AUTO";
    private static final String PROVIDER_AIRPORT = "airport";
    private static final Set<String> INFO_KEYWORDS = Set.of(
            "剩余流量", "距离下次", "套餐到期", "客服邮箱", "支持AI", "官网", "订阅", "流量重置");

    private final ProxyConfigService configService;
    private final ObjectMapper objectMapper;

    private volatile RestTemplate restTemplate;
    private long lastUploadTotal = -1L;
    private long lastDownloadTotal = -1L;
    private long lastSampleTime = 0L;
    private long lastUploadRate = 0L;
    private long lastDownloadRate = 0L;

    public ProxyStatusVO status() {
        ProxyConfigService.ProxyConsoleSettings settings = configService.settings();
        String base = controllerBase(settings.controllerUrl());
        JsonNode group = getJson(base + "/proxies/" + GROUP_PROXY);
        JsonNode autoGroup = getJson(base + "/proxies/" + GROUP_AUTO);
        JsonNode provider = getJson(base + "/providers/proxies/" + PROVIDER_AIRPORT);

        Map<String, JsonNode> providerNodes = new LinkedHashMap<>();
        for (JsonNode node : provider.path("proxies")) {
            providerNodes.put(node.path("name").asText(""), node);
        }
        String current = group.path("now").asText("");
        String autoNode = autoGroup.path("now").asText("");
        List<ProxyNodeVO> nodes = new ArrayList<>();
        JsonNode groupAll = group.path("all");
        if (groupAll.isArray()) {
            for (JsonNode item : groupAll) {
                String name = item.asText("");
                if (!StringUtils.hasText(name) || GROUP_AUTO.equals(name) || "DIRECT".equals(name)
                        || isInfoNode(name)) {
                    continue;
                }
                JsonNode detail = providerNodes.get(name);
                ProxyNodeVO vo = new ProxyNodeVO();
                vo.setName(name);
                vo.setType(detail == null ? "" : detail.path("type").asText(""));
                vo.setAlive(detail == null || detail.path("alive").asBoolean(false));
                vo.setDelay(lastDelay(detail));
                vo.setAutoBest(name.equals(autoNode));
                nodes.add(vo);
            }
        }
        Integer autoDelay = null;
        for (ProxyNodeVO node : nodes) {
            if (node.getName().equals(autoNode)) {
                autoDelay = node.getDelay();
                break;
            }
        }
        if (autoDelay == null && autoGroup.path("history").isArray() && autoGroup.path("history").size() > 0) {
            JsonNode history = autoGroup.path("history");
            autoDelay = history.get(history.size() - 1).path("delay").asInt(0);
        }
        ProxyStatusVO vo = new ProxyStatusVO();
        vo.setControllerUrl(settings.controllerUrl());
        vo.setTestUrl(settings.testUrl());
        vo.setCurrent(current);
        vo.setAutoNode(autoNode);
        vo.setAutoDelay(autoDelay == null ? 0 : autoDelay);
        vo.setNodes(nodes);
        return vo;
    }

    public void select(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException("节点名称不能为空");
        }
        ProxyConfigService.ProxyConsoleSettings settings = configService.settings();
        String base = controllerBase(settings.controllerUrl());
        JsonNode group = getJson(base + "/proxies/" + GROUP_PROXY);
        boolean allowed = false;
        for (JsonNode item : group.path("all")) {
            if (item.asText("").equals(name)) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            throw new BusinessException("代理节点不存在或暂不可用：" + name);
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, String> body = new LinkedHashMap<>();
            body.put("name", name);
            restTemplate().exchange(base + "/proxies/" + GROUP_PROXY, HttpMethod.PUT,
                    new HttpEntity<>(body, headers), Void.class);
        } catch (RestClientException e) {
            log.warn("切换代理节点失败: node={}, error={}", name, e.getMessage());
            throw new BusinessException("切换代理节点失败，请确认代理服务正常运行");
        }
    }

    /**
     * 测试 PROXY 组内全部节点延迟（毫秒）；超时节点值为 0。
     */
    public Map<String, Integer> testDelays() {
        ProxyConfigService.ProxyConsoleSettings settings = configService.settings();
        String base = controllerBase(settings.controllerUrl());
        try {
            URI uri = UriComponentsBuilder.fromUriString(base)
                    .path("/group/" + GROUP_PROXY + "/delay")
                    .queryParam("url", settings.testUrl())
                    .queryParam("timeout", 5000)
                    .build()
                    .encode()
                    .toUri();
            String body = longRestTemplate().getForObject(uri, String.class);
            JsonNode json = objectMapper.readTree(body == null ? "{}" : body);
            Map<String, Integer> result = new LinkedHashMap<>();
            json.fields().forEachRemaining(entry -> {
                String name = entry.getKey();
                if ("DIRECT".equals(name) || isInfoNode(name)) {
                    return;
                }
                result.put(name, entry.getValue().asInt(0));
            });
            return result;
        } catch (RestClientException e) {
            log.warn("代理节点测速失败: {}", e.getMessage());
            throw new BusinessException("节点测速失败，请确认代理服务正常运行");
        } catch (Exception e) {
            log.warn("代理节点测速响应解析失败: {}", e.getMessage());
            throw new BusinessException("节点测速失败");
        }
    }

    /**
     * 读取 mihomo 累计上下行流量与活跃连接，并根据两次采样计算实时速率。
     */
    public ProxyTrafficVO traffic() {
        ProxyConfigService.ProxyConsoleSettings settings = configService.settings();
        String base = controllerBase(settings.controllerUrl());
        JsonNode snapshot = getJson(base + "/connections");
        long uploadTotal = snapshot.path("uploadTotal").asLong(0);
        long downloadTotal = snapshot.path("downloadTotal").asLong(0);
        List<ProxyTrafficVO.ConnectionVO> connections = new ArrayList<>();
        JsonNode array = snapshot.path("connections");
        if (array.isArray()) {
            for (JsonNode item : array) {
                ProxyTrafficVO.ConnectionVO vo = new ProxyTrafficVO.ConnectionVO();
                JsonNode metadata = item.path("metadata");
                vo.setHost(metadata.path("host").asText(metadata.path("destinationIP").asText("")));
                vo.setDestinationIP(metadata.path("destinationIP").asText(""));
                vo.setDestinationPort(metadata.path("destinationPort").asInt(0));
                vo.setNetwork(metadata.path("network").asText(""));
                vo.setType(metadata.path("type").asText(""));
                vo.setRule(item.path("rule").asText(""));
                List<String> chains = new ArrayList<>();
                if (item.path("chains").isArray()) {
                    item.path("chains").forEach(chain -> chains.add(chain.asText("")));
                }
                vo.setChains(String.join(" → ", chains));
                vo.setUpload(item.path("upload").asLong(0));
                vo.setDownload(item.path("download").asLong(0));
                connections.add(vo);
                if (connections.size() >= 50) {
                    break;
                }
            }
        }
        computeRates(uploadTotal, downloadTotal);
        ProxyTrafficVO vo = new ProxyTrafficVO();
        vo.setUploadTotal(uploadTotal);
        vo.setDownloadTotal(downloadTotal);
        vo.setUploadRate(lastUploadRate);
        vo.setDownloadRate(lastDownloadRate);
        vo.setActiveConnections(snapshot.path("connections").isArray()
                ? snapshot.path("connections").size() : 0);
        vo.setConnections(connections);
        return vo;
    }

    private synchronized void computeRates(long uploadTotal, long downloadTotal) {
        long now = System.currentTimeMillis();
        if (lastSampleTime > 0 && now > lastSampleTime) {
            double seconds = (now - lastSampleTime) / 1000.0;
            long uploadDelta = uploadTotal >= lastUploadTotal ? uploadTotal - lastUploadTotal : 0;
            long downloadDelta = downloadTotal >= lastDownloadTotal ? downloadTotal - lastDownloadTotal : 0;
            lastUploadRate = Math.round(uploadDelta / seconds);
            lastDownloadRate = Math.round(downloadDelta / seconds);
        }
        lastUploadTotal = uploadTotal;
        lastDownloadTotal = downloadTotal;
        lastSampleTime = now;
    }

    private JsonNode getJson(String url) {
        try {
            String body = restTemplate().getForObject(url, String.class);
            return objectMapper.readTree(body == null ? "{}" : body);
        } catch (RestClientException e) {
            log.warn("代理控制器请求失败: url={}, error={}", url, e.getMessage());
            throw new BusinessException("无法连接代理控制器，请确认 mihomo 服务已启动且地址配置正确");
        } catch (Exception e) {
            log.warn("代理控制器响应解析失败: url={}, error={}", url, e.getMessage());
            throw new BusinessException("代理控制器响应异常");
        }
    }

    private String controllerBase(String controllerUrl) {
        if (!StringUtils.hasText(controllerUrl)) {
            throw new BusinessException("未配置代理控制器地址，请在「站点配置 → 代理配置」中填写");
        }
        String base = controllerUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            base = "http://" + base;
        }
        return base;
    }

    private Integer lastDelay(JsonNode detail) {
        if (detail == null) {
            return 0;
        }
        JsonNode history = detail.path("history");
        if (history.isArray() && history.size() > 0) {
            return history.get(history.size() - 1).path("delay").asInt(0);
        }
        return 0;
    }

    private boolean isInfoNode(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String keyword : INFO_KEYWORDS) {
            if (name.contains(keyword) || lower.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private RestTemplate restTemplate() {
        if (restTemplate == null) {
            synchronized (this) {
                if (restTemplate == null) {
                    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
                    factory.setConnectTimeout(3000);
                    factory.setReadTimeout(5000);
                    restTemplate = new RestTemplate(factory);
                }
            }
        }
        return restTemplate;
    }

    private RestTemplate longRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(20000);
        return new RestTemplate(factory);
    }
}
