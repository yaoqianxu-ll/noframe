package com.noframe.federation.signature;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ActivityPub HTTP Signature（draft-cavage-http-signatures）验签与签名。
 *
 * <p>验签：解析 Signature 头，按 headers 顺序拼接签名串，拉取 actor 的 publicKeyPem 构造 RSAPublicKey，
 * 以 SHA256withRSA 校验签名；同时校验 Digest 头与正文 SHA-256 一致。</p>
 *
 * <p>签名：用于向关注者 inbox 投递 Accept / Create，采用 RSASHA256，headers 固定为
 * {@code (request-target) host date digest}。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApSignatureService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private static final int MAX_ACTOR_BYTES = 512 * 1024;
    private static final String USER_AGENT = "NOFRAME-ActivityPub/1.0";
    private static final String DEFAULT_HEADERS = "(request-target) host date digest";
    private static final ZoneId GMT = ZoneId.of("GMT");
    private static final Pattern SIGNATURE_PARAM = Pattern.compile("(\\w+)\\s*=\\s*\"([^\"]*)\"");

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper objectMapper;

    /**
     * 校验入站请求签名，成功时返回通过 keyId 拉取到的 actor JSON（供后续解析 inbox / sharedInbox）。
     */
    public JsonNode verify(HttpServletRequest request, byte[] rawBody) {
        String signatureHeader = request.getHeader("Signature");
        if (!StringUtils.hasText(signatureHeader)) {
            throw new HttpSignatureException("缺少 Signature 头");
        }
        Map<String, String> params = parseSignatureParams(signatureHeader);
        String keyId = params.get("keyid");
        String signatureBase64 = params.get("signature");
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(signatureBase64)) {
            throw new HttpSignatureException("Signature 头缺少 keyId 或 signature");
        }
        String headersSpec = StringUtils.hasText(params.get("headers")) ? params.get("headers") : DEFAULT_HEADERS;
        String algorithm = params.get("algorithm");
        if (StringUtils.hasText(algorithm) && !isRsaAlgorithm(algorithm)) {
            throw new HttpSignatureException("不支持的签名算法: " + algorithm);
        }

        verifyDigest(request, rawBody);

        String signingString = buildSigningString(request, headersSpec);
        String actorUrl = stripFragment(keyId);

        RSAPublicKeyHolder holder = fetchActor(actorUrl);
        PublicKey publicKey = parsePublicKey(holder.publicKeyPem());
        try {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(publicKey);
            verifier.update(signingString.getBytes(StandardCharsets.UTF_8));
            boolean valid = verifier.verify(Base64.getDecoder().decode(signatureBase64));
            if (!valid) {
                throw new HttpSignatureException("HTTP 签名校验失败");
            }
        } catch (HttpSignatureException e) {
            throw e;
        } catch (Exception e) {
            throw new HttpSignatureException("HTTP 签名校验异常: " + e.getMessage(), e);
        }
        return holder.actorJson();
    }

    /**
     * 为出站请求生成签名头：Host / Date / Digest / Signature。
     */
    public Map<String, String> sign(String method, URI uri, String body, PrivateKey privateKey, String keyId) {
        try {
            String host = hostHeader(uri);
            String requestTarget = method.toLowerCase(Locale.ROOT) + " " + pathOf(uri);
            String date = DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now(GMT));
            String digest = "SHA-256=" + base64(sha256(body.getBytes(StandardCharsets.UTF_8)));

            String signingString = "(request-target): " + requestTarget
                    + "\nhost: " + host
                    + "\ndate: " + date
                    + "\ndigest: " + digest;
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(privateKey);
            signer.update(signingString.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(signer.sign());

            String signatureHeader = "keyId=\"" + keyId + "\","
                    + "algorithm=\"rsa-sha256\","
                    + "headers=\"" + DEFAULT_HEADERS + "\","
                    + "signature=\"" + signature + "\"";

            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("Host", host);
            headers.put("Date", date);
            headers.put("Digest", digest);
            headers.put("Signature", signatureHeader);
            return headers;
        } catch (Exception e) {
            throw new RuntimeException("生成 HTTP 签名失败: " + e.getMessage(), e);
        }
    }

    /* ---------------- 验签辅助 ---------------- */

    private Map<String, String> parseSignatureParams(String header) {
        Map<String, String> params = new LinkedHashMap<>();
        Matcher matcher = SIGNATURE_PARAM.matcher(header);
        while (matcher.find()) {
            params.put(matcher.group(1).toLowerCase(Locale.ROOT), matcher.group(2));
        }
        return params;
    }

    private boolean isRsaAlgorithm(String algorithm) {
        String lower = algorithm.toLowerCase(Locale.ROOT);
        return lower.equals("rsa-sha256") || lower.equals("hs2019") || lower.contains("rsa");
    }

    private void verifyDigest(HttpServletRequest request, byte[] rawBody) {
        String digestHeader = request.getHeader("Digest");
        if (!StringUtils.hasText(digestHeader)) {
            return;
        }
        for (String part : digestHeader.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String algorithm = part.substring(0, eq).trim();
            String expected = part.substring(eq + 1).trim();
            if (!"SHA-256".equalsIgnoreCase(algorithm)) {
                continue;
            }
            String actual = base64(sha256(rawBody == null ? new byte[0] : rawBody));
            if (!expected.equals(actual)) {
                throw new HttpSignatureException("Digest 校验失败");
            }
            return;
        }
    }

    private String buildSigningString(HttpServletRequest request, String headersSpec) {
        String method = request.getMethod().toLowerCase(Locale.ROOT);
        String path = request.getRequestURI();
        String query = request.getQueryString();
        if (StringUtils.hasText(query)) {
            path = path + "?" + query;
        }
        StringBuilder sb = new StringBuilder();
        String[] headers = headersSpec.trim().split("\\s+");
        for (int i = 0; i < headers.length; i++) {
            String name = headers[i].toLowerCase(Locale.ROOT);
            String value;
            if ("(request-target)".equals(name)) {
                value = method + " " + path;
            } else if (name.startsWith("(")) {
                // (created) / (expires) 等扩展伪头暂不支持
                throw new HttpSignatureException("不支持的签名伪头: " + name);
            } else {
                value = request.getHeader(headers[i]);
                if (value == null) {
                    value = request.getHeader(name);
                }
                if (value == null) {
                    throw new HttpSignatureException("缺少签名所需请求头: " + name);
                }
            }
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(name).append(": ").append(value);
        }
        return sb.toString();
    }

    private RSAPublicKeyHolder fetchActor(String actorUrl) {
        URI uri = parseHttpUri(actorUrl);
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(REQUEST_TIMEOUT)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/activity+json, application/ld+json, application/json")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                throw new HttpSignatureException("获取 actor 失败，状态码: " + response.statusCode());
            }
            byte[] bytes;
            try (InputStream in = response.body()) {
                bytes = in.readNBytes(MAX_ACTOR_BYTES + 1);
            }
            if (bytes.length > MAX_ACTOR_BYTES) {
                throw new HttpSignatureException("actor 文档超过大小限制");
            }
            JsonNode actor = objectMapper.readTree(new String(bytes, StandardCharsets.UTF_8));
            JsonNode publicKeyPemNode = actor.path("publicKey").path("publicKeyPem");
            if (publicKeyPemNode.isMissingNode() || !StringUtils.hasText(publicKeyPemNode.asText())) {
                throw new HttpSignatureException("actor 缺少 publicKey.publicKeyPem");
            }
            return new RSAPublicKeyHolder(actor, publicKeyPemNode.asText());
        } catch (HttpSignatureException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HttpSignatureException("获取 actor 被中断");
        } catch (Exception e) {
            throw new HttpSignatureException("获取 actor 异常: " + e.getMessage(), e);
        }
    }

    private URI parseHttpUri(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (uri.getHost() == null
                    || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
                throw new HttpSignatureException("仅支持 http(s) 地址: " + url);
            }
            return uri;
        } catch (IllegalArgumentException e) {
            throw new HttpSignatureException("非法地址: " + url, e);
        }
    }

    private String stripFragment(String keyId) {
        int hash = keyId.indexOf('#');
        return hash >= 0 ? keyId.substring(0, hash) : keyId;
    }

    private String hostHeader(URI uri) {
        String host = uri.getHost();
        int port = uri.getPort();
        String scheme = uri.getScheme();
        boolean defaultPort = port == -1
                || ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return defaultPort ? host : host + ":" + port;
    }

    private String pathOf(URI uri) {
        String path = StringUtils.hasText(uri.getRawPath()) ? uri.getRawPath() : "/";
        String query = uri.getRawQuery();
        return StringUtils.hasText(query) ? path + "?" + query : path;
    }

    private byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    /* ---------------- PEM 解析 ---------------- */

    public static PublicKey parsePublicKey(String pem) {
        try {
            byte[] der = decodePem(pem);
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (Exception e) {
            throw new HttpSignatureException("解析公钥失败: " + e.getMessage(), e);
        }
    }

    public static PrivateKey parsePrivateKey(String pem) {
        try {
            byte[] der = decodePem(pem);
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new IllegalStateException("解析私钥失败: " + e.getMessage(), e);
        }
    }

    private static byte[] decodePem(String pem) {
        if (!StringUtils.hasText(pem)) {
            throw new IllegalArgumentException("PEM 为空");
        }
        String base64 = pem.replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }

    private record RSAPublicKeyHolder(JsonNode actorJson, String publicKeyPem) {
    }
}
