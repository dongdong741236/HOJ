package top.hcode.hoj.provider.oauth.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Component;
import top.hcode.hoj.pojo.entity.user.OauthConfig;
import top.hcode.hoj.pojo.vo.OAuth2UserInfoVO;
import top.hcode.hoj.provider.oauth.OAuth2Provider;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.concurrent.TimeUnit;

/**
 * GitHub OAuth2提供商实现
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Slf4j
@Component("githubOAuth2Provider")
public class GitHubOAuth2Provider implements OAuth2Provider {
    
    private static final String AUTH_URL = "https://github.com/login/oauth/authorize";
    private static final String TOKEN_URL = "https://github.com/login/oauth/access_token";
    private static final String USER_API = "https://api.github.com/user";
    private static final String USER_EMAIL_API = "https://api.github.com/user/emails";
    
    private final OkHttpClient httpClient;
    
    public GitHubOAuth2Provider() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
    }
    
    @Override
    public String getAuthorizeUrl(OauthConfig config, String state, String baseUrl) {
        try {
            String redirectUri = baseUrl + config.getRedirectUri();
            return AUTH_URL + "?" +
                    "client_id=" + URLEncoder.encode(config.getClientId(), "UTF-8") +
                    "&redirect_uri=" + URLEncoder.encode(redirectUri, "UTF-8") +
                    "&scope=" + URLEncoder.encode(config.getScope(), "UTF-8") +
                    "&state=" + URLEncoder.encode(state, "UTF-8");
        } catch (Exception e) {
            log.error("构建GitHub授权URL失败", e);
            return null;
        }
    }
    
    @Override
    public String getAccessToken(OauthConfig config, String code, String baseUrl) {
        try {
            String redirectUri = baseUrl + config.getRedirectUri();
            
            // 构建请求体
            FormBody formBody = new FormBody.Builder()
                    .add("client_id", config.getClientId())
                    .add("client_secret", config.getClientSecret())
                    .add("code", code)
                    .add("redirect_uri", redirectUri)
                    .build();
            
            Request request = new Request.Builder()
                    .url(TOKEN_URL)
                    .post(formBody)
                    .addHeader("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JSONObject json = JSONUtil.parseObj(responseBody);
                    
                    if (json.containsKey("access_token")) {
                        return json.getStr("access_token");
                    } else {
                        log.error("GitHub获取token失败: {}", responseBody);
                    }
                }
            }
        } catch (IOException e) {
            log.error("GitHub获取访问令牌失败", e);
        }
        return null;
    }
    
    @Override
    public OAuth2UserInfoVO getUserInfo(String accessToken) {
        try {
            Request request = new Request.Builder()
                    .url(USER_API)
                    .addHeader("Authorization", "token " + accessToken)
                    .addHeader("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JSONObject json = JSONUtil.parseObj(responseBody);
                    
                    OAuth2UserInfoVO userInfo = new OAuth2UserInfoVO();
                    userInfo.setOauthId(json.getStr("id"));
                    userInfo.setUsername(json.getStr("login"));
                    userInfo.setEmail(json.getStr("email"));
                    userInfo.setAvatar(json.getStr("avatar_url"));
                    userInfo.setDisplayName(json.getStr("name", json.getStr("login")));
                    userInfo.setProfileUrl(json.getStr("html_url"));
                    userInfo.setProvider("github");
                    
                    // 如果主邮箱为空，尝试获取邮箱列表
                    if (StrUtil.isBlank(userInfo.getEmail())) {
                        userInfo.setEmail(getPrimaryEmail(accessToken));
                    }
                    
                    // 生成建议的用户名
                    userInfo.setSuggestedUsername("gh_" + userInfo.getUsername());
                    
                    return userInfo;
                }
            }
        } catch (IOException e) {
            log.error("GitHub获取用户信息失败", e);
        }
        return null;
    }
    
    /**
     * 获取GitHub主邮箱
     */
    private String getPrimaryEmail(String accessToken) {
        try {
            Request request = new Request.Builder()
                    .url(USER_EMAIL_API)
                    .addHeader("Authorization", "token " + accessToken)
                    .addHeader("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JSONObject json = JSONUtil.parseObj(responseBody);
                    
                    // 查找主邮箱
                    if (json instanceof JSONObject && json.containsKey("email")) {
                        return json.getStr("email");
                    } else if (JSONUtil.isJsonArray(responseBody)) {
                        for (Object item : JSONUtil.parseArray(responseBody)) {
                            JSONObject emailObj = (JSONObject) item;
                            if (emailObj.getBool("primary", false)) {
                                return emailObj.getStr("email");
                            }
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.error("获取GitHub邮箱列表失败", e);
        }
        return null;
    }
    
    @Override
    public String getProviderName() {
        return "GitHub";
    }
}