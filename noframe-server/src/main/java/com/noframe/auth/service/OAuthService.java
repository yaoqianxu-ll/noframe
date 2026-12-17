package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.auth.entity.SysUserOAuth;
import com.noframe.auth.mapper.SysUserOAuthMapper;
import com.noframe.auth.service.OAuthConfigService.ProviderConfig;
import com.noframe.auth.vo.LoginVO;
import com.noframe.auth.vo.OAuthAuthorizeVO;
import com.noframe.auth.vo.OAuthExchangeVO;
import com.noframe.auth.vo.OAuthProviderVO;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.user.entity.SysRole;
import com.noframe.user.entity.SysUser;
import com.noframe.user.entity.SysUserRole;
import com.noframe.user.mapper.SysRoleMapper;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 第三方登录：GitHub / Gitee OAuth2 授权码流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuthService {

    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final Duration EXCHANGE_TTL = Duration.ofSeconds(120);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OAuthConfigService configService;
    private final SysUserOAuthMapper oauthMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final SiteUrlProvider siteUrlProvider;
    private final AdminNotificationService adminNotificationService;

    private RestTemplate restTemplate;

    public List<OAuthProviderVO> providers() {
        return configService.enabledProviders().stream()
                .map(provider -> new OAuthProviderVO(provider.code(), provider.name()))
                .toList();
    }

    /**
     * 生成第三方平台授权地址，state 写入 Redis 防止 CSRF。
     */
    public OAuthAuthorizeVO authorize(String providerCode, String redirect) {
        ProviderConfig provider = configService.requireProvider(providerCode);
        String safeRedirect = sanitizeRedirect(redirect);
        String state = randomToken();
        String callbackUrl = callbackUrl(provider);
        OAuthState stateData = new OAuthState(provider.code(), safeRedirect, callbackUrl);
        try {
            redisTemplate.opsForValue().set(RedisKeys.oauthState(state),
                    objectMapper.writeValueAsString(stateData), STATE_TTL);
        } catch (Exception e) {
            throw new BusinessException("发起第三方登录失败，请稍后重试");
        }
        return new OAuthAuthorizeVO(provider.code(), buildAuthorizeUrl(provider, callbackUrl, state));
    }

    /**
     * 处理第三方平台回调：换取用户信息并绑定 / 创建本站账号，签发一次性交换码。
     */
    public String handleCallback(String providerCode, String code, String state) {
        OAuthState stateData = consumeState(state);
        if (stateData == null) {
            throw new BusinessException("授权已过期，请重新发起第三方登录");
        }
        if (!stateData.provider().equalsIgnoreCase(providerCode)) {
            throw new BusinessException("授权平台不匹配，请重新发起登录");
        }
        ProviderConfig provider = configService.requireProvider(providerCode);
        OAuthProfile profile = fetchProfile(provider, code, stateData.redirectUri());
        SysUser user = resolveUser(provider.code(), profile);
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        String exchangeCode = randomToken();
        OAuthExchangePayload payload = new OAuthExchangePayload(user.getId(), provider.code(), stateData.redirect());
        try {
            redisTemplate.opsForValue().set(RedisKeys.oauthExchangeCode(exchangeCode),
                    objectMapper.writeValueAsString(payload), EXCHANGE_TTL);
        } catch (Exception e) {
            throw new BusinessException("第三方登录失败，请稍后重试");
        }
        return exchangeCode;
    }

    /**
     * 前端使用一次性交换码换取本站登录令牌。
     */
    public OAuthExchangeVO exchange(String code, String ip, String userAgent) {
        String key = RedisKeys.oauthExchangeCode(code);
        String raw;
        try {
            raw = redisTemplate.opsForValue().get(key);
            if (raw != null) {
                redisTemplate.delete(key);
            }
        } catch (RuntimeException e) {
            throw new BusinessException("登录凭证校验失败，请稍后重试");
        }
        if (raw == null) {
            throw new BusinessException("登录凭证已失效，请重新发起第三方登录");
        }
        OAuthExchangePayload payload;
        try {
            payload = objectMapper.readValue(raw, OAuthExchangePayload.class);
        } catch (Exception e) {
            throw new BusinessException("登录凭证无效，请重新发起第三方登录");
        }
        SysUser user = userMapper.selectById(payload.userId());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        LoginVO session = authService.loginByOAuth(user, payload.provider(), ip, userAgent);
        return new OAuthExchangeVO(session, sanitizeRedirect(payload.redirect()));
    }

    private OAuthState consumeState(String state) {
        if (!StringUtils.hasText(state)) {
            return null;
        }
        String key = RedisKeys.oauthState(state.trim());
        try {
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null) {
                return null;
            }
            redisTemplate.delete(key);
            return objectMapper.readValue(raw, OAuthState.class);
        } catch (Exception e) {
            return null;
        }
    }

    private SysUser resolveUser(String provider, OAuthProfile profile) {
        String email = profile.email().trim().toLowerCase(Locale.ROOT);
        SysUserOAuth binding = oauthMapper.selectOne(new LambdaQueryWrapper<SysUserOAuth>()
                .eq(SysUserOAuth::getProvider, provider)
                .eq(SysUserOAuth::getOpenId, profile.openId()));
        LocalDateTime now = LocalDateTime.now();
        if (binding != null) {
            SysUser user = userMapper.selectById(binding.getUserId());
            if (user == null) {
                throw new BusinessException("第三方登录绑定异常，请联系管理员");
            }
            updateBindingProfile(binding, profile, email, now);
            return user;
        }
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email));
        if (user == null) {
            user = createUser(provider, profile, email);
        }
        SysUserOAuth newBinding = new SysUserOAuth();
        newBinding.setUserId(user.getId());
        newBinding.setProvider(provider);
        newBinding.setOpenId(profile.openId());
        newBinding.setLoginName(profile.loginName());
        newBinding.setNickname(profile.nickname());
        newBinding.setAvatar(truncate(profile.avatar(), 500));
        newBinding.setEmail(email);
        newBinding.setLastLoginTime(now);
        oauthMapper.insert(newBinding);
        return user;
    }

    private void updateBindingProfile(SysUserOAuth binding, OAuthProfile profile, String email, LocalDateTime now) {
        binding.setLoginName(profile.loginName());
        binding.setNickname(profile.nickname());
        binding.setAvatar(truncate(profile.avatar(), 500));
        binding.setEmail(email);
        binding.setLastLoginTime(now);
        oauthMapper.updateById(binding);
    }

    private SysUser createUser(String provider, OAuthProfile profile, String email) {
        SysUser user = new SysUser();
        user.setUsername(generateUsername(provider, profile.loginName()));
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setPasswordSet(0);
        String nickname = StringUtils.hasText(profile.nickname()) ? profile.nickname().trim()
                : (StringUtils.hasText(profile.loginName()) ? profile.loginName() : provider + " 用户");
        user.setNickname(truncate(nickname, 64));
        user.setAvatar(truncate(profile.avatar(), 500));
        user.setBio("");
        user.setStatus(1);
        userMapper.insert(user);

        SysRole userRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, "USER"));
        if (userRole == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "系统角色未初始化");
        }
        SysUserRole relation = new SysUserRole();
        relation.setUserId(user.getId());
        relation.setRoleId(userRole.getId());
        userRoleMapper.insert(relation);

        adminNotificationService.notifyAdmins("USER_REGISTER", "新用户注册",
                "用户「" + user.getNickname() + "」（" + user.getEmail() + "）通过 " + provider
                        + " 注册了账号",
                "USER", user.getId(), "/users");
        return user;
    }

    private String generateUsername(String provider, String loginName) {
        String prefix = switch (provider) {
            case OAuthConfigService.GITHUB -> "gh_";
            case OAuthConfigService.GOOGLE -> "gg_";
            case OAuthConfigService.QQ -> "qq_";
            default -> "ge_";
        };
        String raw = loginName == null ? "" : loginName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        String base = prefix + raw;
        if (base.length() > 15) {
            base = base.substring(0, 15);
        }
        if (base.length() < 4) {
            base = base + "user";
        }
        String candidate = base;
        int attempts = 0;
        while (userMapper.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, candidate))) {
            attempts++;
            if (attempts > 20) {
                candidate = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
                break;
            }
            String suffix = String.valueOf(1000 + RANDOM.nextInt(9000));
            candidate = base.substring(0, Math.min(base.length(), 20 - suffix.length())) + suffix;
        }
        return candidate;
    }

    private OAuthProfile fetchProfile(ProviderConfig provider, String code, String redirectUri) {
        if (OAuthConfigService.GITHUB.equals(provider.code())) {
            return fetchGithubProfile(provider, code, redirectUri);
        }
        if (OAuthConfigService.GOOGLE.equals(provider.code())) {
            return fetchGoogleProfile(provider, code, redirectUri);
        }
        if (OAuthConfigService.QQ.equals(provider.code())) {
            return fetchQqProfile(provider, code, redirectUri);
        }
        return fetchGiteeProfile(provider, code, redirectUri);
    }

    private OAuthProfile fetchQqProfile(ProviderConfig provider, String code, String redirectUri) {
        try {
            RestTemplate client = restTemplate();
            URI tokenUri = UriComponentsBuilder.fromHttpUrl("https://graph.qq.com/oauth2.0/token")
                    .queryParam("grant_type", "authorization_code")
                    .queryParam("client_id", provider.clientId())
                    .queryParam("client_secret", provider.clientSecret())
                    .queryParam("code", code)
                    .queryParam("redirect_uri", redirectUri)
                    .queryParam("fmt", "json")
                    .build().encode().toUri();
            String tokenBody = client.getForObject(tokenUri, String.class);
            JsonNode tokenJson = parseQqJson(tokenBody);
            String accessToken = tokenJson.path("access_token").asText("");
            if (!StringUtils.hasText(accessToken)) {
                String message = tokenJson.path("error_description").asText(tokenJson.path("error").asText("请重试"));
                throw new BusinessException("QQ 授权失败：" + message);
            }
            URI meUri = UriComponentsBuilder.fromHttpUrl("https://graph.qq.com/oauth2.0/me")
                    .queryParam("access_token", accessToken)
                    .queryParam("fmt", "json")
                    .build().encode().toUri();
            JsonNode meJson = parseQqJson(client.getForObject(meUri, String.class));
            String openId = meJson.path("openid").asText("");
            if (!StringUtils.hasText(openId)) {
                throw new BusinessException("QQ 用户标识获取失败");
            }
            URI infoUri = UriComponentsBuilder.fromHttpUrl("https://graph.qq.com/user/get_user_info")
                    .queryParam("access_token", accessToken)
                    .queryParam("oauth_consumer_key", provider.clientId())
                    .queryParam("openid", openId)
                    .queryParam("fmt", "json")
                    .build().encode().toUri();
            JsonNode user = parseQqJson(client.getForObject(infoUri, String.class));
            if (user.has("ret") && user.path("ret").asInt(0) != 0) {
                throw new BusinessException("QQ 授权失败："
                        + user.path("msg").asText("获取用户信息失败"));
            }
            String nickname = text(user.path("nickname"));
            if (!StringUtils.hasText(nickname)) {
                nickname = "QQ 用户";
            }
            String avatar = text(user.path("figureurl_qq_2"));
            if (!StringUtils.hasText(avatar)) {
                avatar = text(user.path("figureurl_qq"));
            }
            if (!StringUtils.hasText(avatar)) {
                avatar = text(user.path("figureurl_1"));
            }
            // QQ 互联不返回邮箱，先使用占位邮箱，用户可在个人中心绑定真实邮箱
            String email = openId.toLowerCase(Locale.ROOT) + "@qq-oauth.local";
            return new OAuthProfile(openId, openId, nickname, avatar, email);
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientResponseException e) {
            log.warn("QQ OAuth 请求失败: {}", e.getMessage());
            throw new BusinessException("QQ 授权失败：" + extractOAuthError(e.getResponseBodyAsString()));
        } catch (RestClientException e) {
            log.warn("QQ OAuth 请求失败: {}", e.getMessage());
            throw new BusinessException("QQ 登录服务暂时不可用，请稍后重试");
        } catch (Exception e) {
            log.warn("QQ OAuth 响应解析失败: {}", e.getMessage());
            throw new BusinessException("QQ 登录失败，请稍后重试");
        }
    }

    private JsonNode parseQqJson(String body) throws Exception {
        String text = body == null ? "{}" : body.trim();
        if (text.startsWith("callback(")) {
            int end = text.lastIndexOf(')');
            if (end > 9) {
                text = text.substring(9, end).trim();
            }
            if (text.endsWith(";")) {
                text = text.substring(0, text.length() - 1).trim();
            }
        }
        return objectMapper.readTree(text);
    }

    private OAuthProfile fetchGithubProfile(ProviderConfig provider, String code, String redirectUri) {
        try {
            HttpHeaders tokenHeaders = new HttpHeaders();
            tokenHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            tokenHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("client_id", provider.clientId());
            form.add("client_secret", provider.clientSecret());
            form.add("code", code);
            form.add("redirect_uri", redirectUri);
            String tokenBody = restTemplate().postForObject("https://github.com/login/oauth/access_token",
                    new HttpEntity<>(form, tokenHeaders), String.class);
            JsonNode tokenJson = objectMapper.readTree(tokenBody == null ? "{}" : tokenBody);
            String accessToken = tokenJson.path("access_token").asText("");
            if (!StringUtils.hasText(accessToken)) {
                throw new BusinessException("GitHub 授权失败：" +
                        tokenJson.path("error_description").asText(tokenJson.path("error").asText("请重试")));
            }
            HttpHeaders authHeaders = new HttpHeaders();
            authHeaders.setBearerAuth(accessToken);
            authHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
            authHeaders.set("User-Agent", "NOFRAME");
            ResponseEntity<String> userResp = restTemplate().exchange("https://api.github.com/user",
                    HttpMethod.GET, new HttpEntity<>(authHeaders), String.class);
            JsonNode user = objectMapper.readTree(userResp.getBody() == null ? "{}" : userResp.getBody());
            String openId = user.path("id").asText("");
            if (!StringUtils.hasText(openId)) {
                throw new BusinessException("GitHub 用户信息获取失败");
            }
            String email = text(user.path("email"));
            if (!StringUtils.hasText(email)) {
                email = fetchGithubEmail(authHeaders);
            }
            if (!StringUtils.hasText(email)) {
                throw new BusinessException("GitHub 账号未提供可用邮箱，请先在 GitHub 公开邮箱或授权邮箱权限");
            }
            String login = text(user.path("login"));
            String name = text(user.path("name"));
            return new OAuthProfile(openId, login, StringUtils.hasText(name) ? name : login,
                    text(user.path("avatar_url")), email);
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            log.warn("GitHub OAuth 请求失败: {}", e.getMessage());
            throw new BusinessException("GitHub 登录服务暂时不可用，请稍后重试");
        } catch (Exception e) {
            log.warn("GitHub OAuth 响应解析失败: {}", e.getMessage());
            throw new BusinessException("GitHub 登录失败，请稍后重试");
        }
    }

    private String fetchGithubEmail(HttpHeaders headers) {
        try {
            ResponseEntity<String> resp = restTemplate().exchange("https://api.github.com/user/emails",
                    HttpMethod.GET, new HttpEntity<>(headers), String.class);
            JsonNode array = objectMapper.readTree(resp.getBody() == null ? "[]" : resp.getBody());
            if (!array.isArray()) {
                return "";
            }
            String verifiedEmail = "";
            for (JsonNode item : array) {
                String email = text(item.path("email"));
                boolean primary = item.path("primary").asBoolean(false);
                boolean verified = item.path("verified").asBoolean(false);
                if (primary && verified && StringUtils.hasText(email)) {
                    return email;
                }
                if (verified && !StringUtils.hasText(verifiedEmail) && StringUtils.hasText(email)) {
                    verifiedEmail = email;
                }
            }
            return verifiedEmail;
        } catch (Exception e) {
            return "";
        }
    }

    private OAuthProfile fetchGoogleProfile(ProviderConfig provider, String code, String redirectUri) {
        try {
            RestTemplate client = googleRestTemplate();
            HttpHeaders tokenHeaders = new HttpHeaders();
            tokenHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            tokenHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("code", code);
            form.add("client_id", provider.clientId());
            form.add("client_secret", provider.clientSecret());
            form.add("redirect_uri", redirectUri);
            String tokenBody = client.postForObject("https://oauth2.googleapis.com/token",
                    new HttpEntity<>(form, tokenHeaders), String.class);
            JsonNode tokenJson = objectMapper.readTree(tokenBody == null ? "{}" : tokenBody);
            String accessToken = tokenJson.path("access_token").asText("");
            if (!StringUtils.hasText(accessToken)) {
                throw new BusinessException("Google 授权失败：" +
                        tokenJson.path("error_description").asText(tokenJson.path("error").asText("请重试")));
            }
            HttpHeaders authHeaders = new HttpHeaders();
            authHeaders.setBearerAuth(accessToken);
            authHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
            ResponseEntity<String> userResp = client.exchange(
                    "https://www.googleapis.com/oauth2/v3/userinfo",
                    HttpMethod.GET, new HttpEntity<>(authHeaders), String.class);
            JsonNode user = objectMapper.readTree(userResp.getBody() == null ? "{}" : userResp.getBody());
            String openId = text(user.path("sub"));
            if (!StringUtils.hasText(openId)) {
                throw new BusinessException("Google 用户信息获取失败");
            }
            String email = text(user.path("email"));
            if (!StringUtils.hasText(email)) {
                throw new BusinessException("Google 账号未提供可用邮箱");
            }
            if (user.has("email_verified") && !user.path("email_verified").asBoolean(true)) {
                throw new BusinessException("Google 账号邮箱未验证，请先完成邮箱验证");
            }
            String name = text(user.path("name"));
            String loginName = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
            return new OAuthProfile(openId, loginName, StringUtils.hasText(name) ? name : loginName,
                    text(user.path("picture")), email);
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientResponseException e) {
            log.warn("Google OAuth 请求失败: {}", e.getMessage());
            String message = extractOAuthError(e.getResponseBodyAsString());
            throw new BusinessException("Google 授权失败：" + message);
        } catch (RestClientException e) {
            log.warn("Google OAuth 请求失败: {}", e.getMessage());
            throw new BusinessException("Google 登录服务暂时不可用，请稍后重试");
        } catch (Exception e) {
            log.warn("Google OAuth 响应解析失败: {}", e.getMessage());
            throw new BusinessException("Google 登录失败，请稍后重试");
        }
    }

    private OAuthProfile fetchGiteeProfile(ProviderConfig provider, String code, String redirectUri) {
        try {
            HttpHeaders tokenHeaders = new HttpHeaders();
            tokenHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            tokenHeaders.setAccept(List.of(MediaType.APPLICATION_JSON));
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("code", code);
            form.add("client_id", provider.clientId());
            form.add("client_secret", provider.clientSecret());
            form.add("redirect_uri", redirectUri);
            String tokenBody = restTemplate().postForObject("https://gitee.com/oauth/token",
                    new HttpEntity<>(form, tokenHeaders), String.class);
            JsonNode tokenJson = objectMapper.readTree(tokenBody == null ? "{}" : tokenBody);
            String accessToken = tokenJson.path("access_token").asText("");
            if (!StringUtils.hasText(accessToken)) {
                throw new BusinessException("Gitee 授权失败：" +
                        tokenJson.path("error_description").asText(tokenJson.path("error").asText("请重试")));
            }
            String userUrl = "https://gitee.com/api/v5/user?access_token="
                    + URLEncoder.encode(accessToken, StandardCharsets.UTF_8);
            String userBody = restTemplate().getForObject(userUrl, String.class);
            JsonNode user = objectMapper.readTree(userBody == null ? "{}" : userBody);
            String openId = user.path("id").asText("");
            if (!StringUtils.hasText(openId)) {
                throw new BusinessException("Gitee 用户信息获取失败");
            }
            String email = text(user.path("email"));
            if (!StringUtils.hasText(email)) {
                throw new BusinessException("Gitee 账号未公开邮箱，请先在 Gitee 设置中公开邮箱后重试");
            }
            String login = text(user.path("login"));
            String name = text(user.path("name"));
            return new OAuthProfile(openId, login, StringUtils.hasText(name) ? name : login,
                    text(user.path("avatar_url")), email);
        } catch (BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            log.warn("Gitee OAuth 请求失败: {}", e.getMessage());
            throw new BusinessException("Gitee 登录服务暂时不可用，请稍后重试");
        } catch (Exception e) {
            log.warn("Gitee OAuth 响应解析失败: {}", e.getMessage());
            throw new BusinessException("Gitee 登录失败，请稍后重试");
        }
    }

    private RestTemplate restTemplate() {
        if (restTemplate == null) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(8000);
            factory.setReadTimeout(8000);
            restTemplate = new RestTemplate(factory);
        }
        return restTemplate;
    }

    /**
     * Google OAuth 请求客户端：配置了代理时通过代理访问（国内服务器无法直连 Google）。
     */
    private RestTemplate googleRestTemplate() {
        String proxyUrl = configService.settings().googleProxy();
        if (!StringUtils.hasText(proxyUrl)) {
            return restTemplate();
        }
        String value = proxyUrl.trim();
        if (!value.contains("://")) {
            value = "http://" + value;
        }
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            int port = uri.getPort();
            if (!StringUtils.hasText(host) || port <= 0) {
                throw new IllegalArgumentException("invalid proxy");
            }
            String scheme = uri.getScheme() == null ? "http" : uri.getScheme().toLowerCase(Locale.ROOT);
            Proxy.Type type = "socks5".equals(scheme) || "socks".equals(scheme)
                    ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setProxy(new Proxy(type, new InetSocketAddress(host, port)));
            factory.setConnectTimeout(10000);
            factory.setReadTimeout(15000);
            return new RestTemplate(factory);
        } catch (Exception e) {
            throw new BusinessException("Google OAuth 代理地址格式不正确，请填写如 http://127.0.0.1:7890 或 socks5://127.0.0.1:7890");
        }
    }

    private String callbackUrl(ProviderConfig provider) {
        return siteUrlProvider.domain() + "/api/v1/auth/oauth/"
                + provider.code().toLowerCase(Locale.ROOT) + "/callback";
    }

    private String buildAuthorizeUrl(ProviderConfig provider, String callbackUrl, String state) {
        String redirect = URLEncoder.encode(callbackUrl, StandardCharsets.UTF_8);
        String encodedState = URLEncoder.encode(state, StandardCharsets.UTF_8);
        String clientId = URLEncoder.encode(provider.clientId(), StandardCharsets.UTF_8);
        if (OAuthConfigService.GITHUB.equals(provider.code())) {
            return "https://github.com/login/oauth/authorize?client_id=" + clientId
                    + "&redirect_uri=" + redirect
                    + "&scope=" + URLEncoder.encode("read:user user:email", StandardCharsets.UTF_8)
                    + "&state=" + encodedState;
        }
        if (OAuthConfigService.GOOGLE.equals(provider.code())) {
            return "https://accounts.google.com/o/oauth2/v2/auth?client_id=" + clientId
                    + "&redirect_uri=" + redirect
                    + "&response_type=code"
                    + "&scope=" + URLEncoder.encode("openid email profile", StandardCharsets.UTF_8)
                    + "&state=" + encodedState
                    + "&prompt=select_account";
        }
        if (OAuthConfigService.QQ.equals(provider.code())) {
            return "https://graph.qq.com/oauth2.0/authorize?response_type=code&client_id=" + clientId
                    + "&redirect_uri=" + redirect
                    + "&scope=" + URLEncoder.encode("get_user_info", StandardCharsets.UTF_8)
                    + "&state=" + encodedState;
        }
        return "https://gitee.com/oauth/authorize?client_id=" + clientId
                + "&redirect_uri=" + redirect
                + "&response_type=code"
                + "&scope=" + URLEncoder.encode("user_info emails", StandardCharsets.UTF_8)
                + "&state=" + encodedState;
    }

    private String sanitizeRedirect(String redirect) {
        if (!StringUtils.hasText(redirect)) {
            return "/";
        }
        String value = redirect.trim();
        if (!value.startsWith("/") || value.startsWith("//") || value.contains("://")
                || value.contains("\r") || value.contains("\n") || value.contains("\\")) {
            return "/";
        }
        return value.length() > 255 ? "/" : value;
    }

    private String randomToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String extractOAuthError(String body) {
        try {
            JsonNode node = objectMapper.readTree(body == null ? "{}" : body);
            String description = text(node.path("error_description"));
            if (StringUtils.hasText(description)) {
                return description;
            }
            String error = text(node.path("error"));
            if (StringUtils.hasText(error)) {
                return error;
            }
        } catch (Exception ignored) {
            // 响应不是 JSON 时回退为通用提示
        }
        return "请检查 Client ID、Client Secret 与回调地址配置";
    }

    private String text(JsonNode node) {
        return node == null || node.isNull() ? "" : node.asText();
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private record OAuthProfile(String openId, String loginName, String nickname, String avatar, String email) {
    }

    public record OAuthState(String provider, String redirect, String redirectUri) {
    }

    public record OAuthExchangePayload(Long userId, String provider, String redirect) {
    }
}
