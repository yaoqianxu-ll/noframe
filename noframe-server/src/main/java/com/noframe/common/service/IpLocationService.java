package com.noframe.common.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.xdb.Searcher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * 离线 IP 属地解析：返回 IP 所属省份简称。
 */
@Slf4j
@Service
public class IpLocationService {

    private static final String UNKNOWN = "未知";
    private static final String PRIVATE = "本地";

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private static final Charset GBK = Charset.forName("GBK");
    private static final String PCONLINE_URL =
            "https://whois.pconline.com.cn/ipJson.jsp?json=true&ip=";
    private static final String PCONLINE_CURRENT_URL =
            "https://whois.pconline.com.cn/ipJson.jsp?json=true";
    private static final long LOCAL_AUTO_TTL_MS = 10 * 60 * 1000L;

    /** 省份后缀按长度从长到短匹配，保证「广西壮族自治区」等能正确截断 */
    private static final List<String> PROVINCE_SUFFIXES = List.of(
            "壮族自治区", "回族自治区", "维吾尔自治区", "特别行政区", "自治区", "省", "市");

    @Value("${noframe.ip-location.local-fallback:}")
    private String localFallback;

    private volatile Searcher searcher;
    private volatile String autoLocalLocation;
    private volatile long autoLocalExpireAt;

    @PostConstruct
    public void init() {
        try (InputStream inputStream = new ClassPathResource("ip2region.xdb").getInputStream()) {
            byte[] content = inputStream.readAllBytes();
            searcher = Searcher.newWithBuffer(content);
            log.info("IP 属地库加载成功: ip2region.xdb, {} bytes", content.length);
        } catch (Exception e) {
            log.warn("IP 属地库加载失败，个人资料将不显示 IP 属地: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void destroy() {
        Searcher current = searcher;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ignored) {
                // 忽略关闭异常
            }
        }
    }

    /**
     * 解析 IP 所属省份，例如「广东」「北京」；无法识别时返回 null。
     */
    public String lookupProvince(String ip) {
        Searcher current = searcher;
        if (current == null || !StringUtils.hasText(ip)) {
            return null;
        }
        String value = ip.trim();
        if (isPrivateIp(value)) {
            return resolveLocalFallback();
        }
        if (!value.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
            return null;
        }
        try {
            String region = current.search(value);
            String province = extractProvince(region);
            if (province == null) {
                // 离线库对部分移动 IP 只有国家/运营商信息，回退到在线接口补全省份
                province = lookupFromPconline(value);
            }
            return province;
        } catch (Exception e) {
            log.debug("IP 属地解析失败: ip={}, error={}", value, e.getMessage());
            return null;
        }
    }

    private String resolveLocalFallback() {
        String fallback = localFallback == null ? "" : localFallback.trim();
        if (!StringUtils.hasText(fallback)) {
            return PRIVATE;
        }
        if (!"auto".equalsIgnoreCase(fallback)) {
            return normalize(fallback);
        }
        long now = System.currentTimeMillis();
        String cached = autoLocalLocation;
        if (cached != null && autoLocalExpireAt > now) {
            return cached;
        }
        String location = lookupPconline(PCONLINE_CURRENT_URL, "current");
        String result = location == null ? PRIVATE : location;
        autoLocalLocation = result;
        autoLocalExpireAt = now + LOCAL_AUTO_TTL_MS;
        return result;
    }

    private String lookupFromPconline(String ip) {
        return lookupPconline(PCONLINE_URL + URLEncoder.encode(ip, StandardCharsets.UTF_8), ip);
    }

    private String lookupPconline(String url, String tag) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("User-Agent", "NOFRAME/1.0")
                    .GET()
                    .build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(request,
                    HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return null;
            }
            JsonNode body = JSON.readTree(new String(response.body(), GBK));
            String province = body.path("pro").asText("").trim();
            if (StringUtils.hasText(province) && !isUnknown(province)) {
                return normalize(province);
            }
            String city = body.path("city").asText("").trim();
            return StringUtils.hasText(city) && !isUnknown(city) ? normalize(city) : null;
        } catch (Exception e) {
            log.debug("在线 IP 属地查询失败: ip={}, error={}", tag, e.getMessage());
            return null;
        }
    }

    private boolean isPrivateIp(String ip) {
        if ("127.0.0.1".equals(ip) || "0.0.0.0".equals(ip) || "::1".equals(ip)
                || "localhost".equalsIgnoreCase(ip)) {
            return true;
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("169.254.")) {
            return true;
        }
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length >= 2) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    private String extractProvince(String region) {
        if (!StringUtils.hasText(region)) {
            return null;
        }
        String[] parts = region.split("\\|", -1);
        if (parts.length < 3) {
            return null;
        }
        // ip2region 标准格式：国家|区域|省份|城市|ISP
        // 当前数据格式：国家|省份|城市|ISP|国家代码（末尾为两位国家码）
        boolean withCountryCode = parts.length >= 5
                && parts[4].trim().matches("[A-Za-z]{2}");
        String country = parts[0].trim();
        String province = (withCountryCode ? parts[1] : parts[2]).trim();
        String city = (withCountryCode ? parts[2] : (parts.length > 3 ? parts[3] : "0")).trim();
        String countryCode = withCountryCode ? parts[4].trim().toUpperCase(Locale.ROOT) : "";
        if (isUnknown(province)) {
            if ("中国".equals(country)) {
                return isUnknown(city) ? null : normalize(city);
            }
            return countryName(country, countryCode);
        }
        if ("中国".equals(country)) {
            return normalize(province);
        }
        return countryName(country, countryCode);
    }

    private String countryName(String country, String countryCode) {
        if (isUnknown(country)) {
            return null;
        }
        if (countryCode.matches("[A-Z]{2}")) {
            String localized = Locale.forLanguageTag("und-" + countryCode)
                    .getDisplayCountry(Locale.CHINA);
            if (StringUtils.hasText(localized) && !countryCode.equalsIgnoreCase(localized)) {
                return localized;
            }
        }
        return country;
    }

    private String normalize(String value) {
        String name = value.trim();
        for (String suffix : PROVINCE_SUFFIXES) {
            if (name.endsWith(suffix) && name.length() > suffix.length()) {
                return name.substring(0, name.length() - suffix.length());
            }
        }
        return name;
    }

    private boolean isUnknown(String value) {
        return !StringUtils.hasText(value) || "0".equals(value) || UNKNOWN.equals(value);
    }
}
