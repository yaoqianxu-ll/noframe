package com.noframe.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.model.AiChunkDocument;
import com.noframe.ai.model.AiChunkHit;
import com.noframe.common.exception.BusinessException;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.entity.ContentType;
import org.apache.http.nio.entity.NStringEntity;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.ResponseException;
import org.elasticsearch.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 语义索引的 Elasticsearch 7.17 低层客户端。
 *
 * <p>7.17 没有原生 kNN 查询，使用 dense_vector + script_score 做精确余弦检索；
 * 个人站内容规模较小，完全够用。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiEsClient {

    public static final String INDEX_NAME = "noframe_ai_chunks";

    private final ObjectMapper objectMapper;

    @Value("${easy-es.enable:true}")
    private boolean esEnabled;

    @Value("${easy-es.address:localhost:9200}")
    private String address;

    @Value("${easy-es.schema:http}")
    private String schema;

    @Value("${easy-es.username:}")
    private String username;

    @Value("${easy-es.password:}")
    private String password;

    private volatile RestClient client;

    public boolean indexExists(String index) {
        try {
            Response response = perform(new Request("HEAD", "/" + index));
            return response.getStatusLine().getStatusCode() == 200;
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() == 404) {
                return false;
            }
            throw unavailable(e);
        } catch (IOException e) {
            throw unavailable(e);
        }
    }

    public void recreateIndex(String index, int dims) {
        try {
            perform(new Request("DELETE", "/" + index));
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                throw unavailable(e);
            }
        } catch (IOException e) {
            throw unavailable(e);
        }
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("chunkId", Map.of("type", "keyword"));
        properties.put("contentType", Map.of("type", "keyword"));
        properties.put("bizId", Map.of("type", "long"));
        properties.put("title", Map.of("type", "text", "analyzer", "standard"));
        properties.put("slug", Map.of("type", "keyword"));
        properties.put("heading", Map.of("type", "text", "analyzer", "standard"));
        properties.put("content", Map.of("type", "text", "analyzer", "standard"));
        properties.put("url", Map.of("type", "keyword", "index", false));
        properties.put("publishTime", Map.of("type", "keyword", "index", false));
        properties.put("viewCount", Map.of("type", "long", "index", false));
        Map<String, Object> embedding = new LinkedHashMap<>();
        embedding.put("type", "dense_vector");
        embedding.put("dims", dims);
        embedding.put("index", false);
        embedding.put("similarity", "cosine");
        properties.put("embedding", embedding);

        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("settings", Map.of("number_of_shards", 1, "number_of_replicas", 0));
        mapping.put("mappings", Map.of("properties", properties));
        Request request = new Request("PUT", "/" + index);
        request.setJsonEntity(writeJson(mapping));
        execute(request);
    }

    public void bulkIndex(String index, List<AiChunkDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        StringBuilder ndjson = new StringBuilder();
        try {
            for (AiChunkDocument document : documents) {
                Map<String, Object> action = Map.of("index", Map.of("_id", document.chunkId()));
                ndjson.append(objectMapper.writeValueAsString(action)).append('\n');
                ndjson.append(objectMapper.writeValueAsString(document.source())).append('\n');
            }
        } catch (Exception e) {
            throw new BusinessException("语义索引文档序列化失败");
        }
        Request request = new Request("POST", "/" + index + "/_bulk");
        request.setEntity(new NStringEntity(ndjson.toString(),
                ContentType.create("application/x-ndjson", StandardCharsets.UTF_8)));
        JsonNode root;
        try {
            root = readJson(execute(request));
        } catch (IOException e) {
            throw unavailable(e);
        }
        if (root.path("errors").asBoolean(false)) {
            String reason = root.path("items").path(0).path("index").path("error").path("reason").asText("未知错误");
            throw new BusinessException("语义索引写入失败：" + reason);
        }
    }

    public void refresh(String index) {
        try {
            perform(new Request("POST", "/" + index + "/_refresh"));
        } catch (IOException e) {
            log.debug("刷新语义索引失败: {}", e.getMessage());
        }
    }

    public void deleteByBiz(String index, String contentType, Long bizId) {
        Map<String, Object> body = Map.of("query", Map.of("bool", Map.of(
                "filter", List.of(
                        Map.of("term", Map.of("contentType", contentType)),
                        Map.of("term", Map.of("bizId", bizId))))));
        Request request = new Request("POST", "/" + index + "/_delete_by_query?conflicts=proceed");
        request.setJsonEntity(writeJson(body));
        try {
            perform(request);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                throw unavailable(e);
            }
        } catch (IOException e) {
            throw unavailable(e);
        }
    }

    public long count(String index) {
        try {
            JsonNode root = readJson(perform(new Request("GET", "/" + index + "/_count")));
            return root.path("count").asLong(0);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() == 404) {
                return 0;
            }
            throw unavailable(e);
        } catch (IOException e) {
            throw unavailable(e);
        }
    }

    public List<AiChunkHit> searchVector(String index, List<Float> vector, int size,
                                         String type, double minScore) {
        Map<String, Object> script = new LinkedHashMap<>();
        script.put("source", "cosineSimilarity(params.query_vector, 'embedding') + 1.0");
        script.put("params", Map.of("query_vector", vector));
        Map<String, Object> scriptScore = new LinkedHashMap<>();
        Map<String, Object> filter = filterQuery(type);
        scriptScore.put("query", filter == null ? Map.of("match_all", Map.of()) : filter);
        scriptScore.put("script", script);
        Map<String, Object> body = searchBody(size, Map.of("script_score", scriptScore));
        return search(index, body).stream()
                .filter(hit -> hit.score() - 1.0 >= minScore)
                .toList();
    }

    public List<AiChunkHit> searchKeyword(String index, String query, int size, String type) {
        Map<String, Object> multiMatch = Map.of("multi_match", Map.of(
                "query", query,
                "fields", List.of("title^2", "heading^1.5", "content")));
        Map<String, Object> bool = new LinkedHashMap<>();
        bool.put("must", List.of(multiMatch));
        Map<String, Object> filter = filterQuery(type);
        if (filter != null) {
            bool.put("filter", List.of(filter));
        }
        return search(index, searchBody(size, Map.of("bool", bool)));
    }

    private Map<String, Object> searchBody(int size, Map<String, Object> query) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("size", size);
        body.put("_source", Map.of("excludes", List.of("embedding")));
        body.put("query", query);
        return body;
    }

    private Map<String, Object> filterQuery(String type) {
        if (!StringUtils.hasText(type) || "ALL".equalsIgnoreCase(type)) {
            return null;
        }
        return Map.of("term", Map.of("contentType", type.trim().toUpperCase()));
    }

    private List<AiChunkHit> search(String index, Map<String, Object> body) {
        Request request = new Request("POST", "/" + index + "/_search");
        request.setJsonEntity(writeJson(body));
        try {
            JsonNode root = readJson(perform(request));
            List<AiChunkHit> hits = new ArrayList<>();
            for (JsonNode hit : root.path("hits").path("hits")) {
                JsonNode source = hit.path("_source");
                if (source.isMissingNode()) {
                    continue;
                }
                hits.add(new AiChunkHit(
                        source.path("chunkId").asText(""),
                        source.path("contentType").asText(""),
                        source.path("bizId").asLong(),
                        source.path("title").asText(""),
                        source.path("slug").asText(""),
                        source.path("heading").asText(""),
                        source.path("content").asText(""),
                        source.path("url").asText(""),
                        source.path("viewCount").asLong(0),
                        hit.path("_score").asDouble(0D)));
            }
            return hits;
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() == 404) {
                return List.of();
            }
            throw unavailable(e);
        } catch (IOException e) {
            throw unavailable(e);
        }
    }

    private JsonNode readJson(Response response) throws IOException {
        if (response.getEntity() == null) {
            return objectMapper.createObjectNode();
        }
        try (InputStream stream = response.getEntity().getContent()) {
            return objectMapper.readTree(stream);
        }
    }

    private Response execute(Request request) {
        try {
            return perform(request);
        } catch (IOException e) {
            throw unavailable(e);
        }
    }

    private Response perform(Request request) throws IOException {
        RestClient current = client();
        if (StringUtils.hasText(username)) {
            String token = Base64.getEncoder().encodeToString(
                    (username + ":" + password).getBytes(StandardCharsets.UTF_8));
            request.setOptions(RequestOptions.DEFAULT.toBuilder()
                    .addHeader("Authorization", "Basic " + token)
                    .build());
        }
        return current.performRequest(request);
    }

    private RestClient client() {
        if (!esEnabled) {
            throw new BusinessException("Elasticsearch 未启用，无法使用语义检索");
        }
        RestClient current = client;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (client == null) {
                client = RestClient.builder(httpHost())
                        .setRequestConfigCallback(config -> config
                                .setConnectTimeout(3000)
                                .setSocketTimeout(60000))
                        .build();
            }
            return client;
        }
    }

    private HttpHost httpHost() {
        String value = address == null ? "localhost:9200" : address.trim().split(",")[0].trim();
        try {
            if (value.contains("://")) {
                URI uri = URI.create(value);
                return new HttpHost(uri.getHost(), uri.getPort() > 0 ? uri.getPort() : 9200,
                        uri.getScheme() == null ? schema : uri.getScheme());
            }
            int colon = value.lastIndexOf(':');
            if (colon > 0) {
                return new HttpHost(value.substring(0, colon),
                        Integer.parseInt(value.substring(colon + 1)), schema);
            }
            return new HttpHost(value, 9200, schema);
        } catch (RuntimeException e) {
            throw new BusinessException("Elasticsearch 地址配置不正确");
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("语义索引请求序列化失败");
        }
    }

    private BusinessException unavailable(Exception e) {
        log.warn("语义索引 Elasticsearch 请求失败: {}", e.getMessage());
        return new BusinessException("语义索引服务暂时不可用");
    }

    @PreDestroy
    public void close() {
        RestClient current = client;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
                // 关闭失败不影响进程退出
            }
        }
    }
}
