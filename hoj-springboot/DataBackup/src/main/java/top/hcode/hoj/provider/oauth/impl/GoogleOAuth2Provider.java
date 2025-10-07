package top.hcode.hoj.provider.oauth.impl;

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
 * Google OAuth2提供商实现
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Slf4j
@Component("googleOAuth2Provider")
public class GoogleOAuth2Provider implements OAuth2Provider {
    
    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USER_INFO_URL = "https://www.googleapis.com/oauth2/v2/userinfo";
    
    private final OkHttpClient httpClient;
    
    public GoogleOAuth2Provider() {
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
                    "&response_type=code" +
                    "&scope=" + URLEncoder.encode(config.getScope(), "UTF-8") +
                    "&state=" + URLEncoder.encode(state, "UTF-8") +
                    "&access_type=online";
        } catch (Exception e) {
            log.error("构建Google授权URL失败", e);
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
                    .add("grant_type", "authorization_code")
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
                        log.error("Google获取token失败: {}", responseBody);
                    }
                }
            }
        } catch (IOException e) {
            log.error("Google获取访问令牌失败", e);
        }
        return null;
    }
    
    @Override
    public OAuth2UserInfoVO getUserInfo(String accessToken) {
        try {
            Request request = new Request.Builder()
                    .url(USER_INFO_URL)
                    .addHeader("Authorization", "Bearer " + accessToken)
                    .addHeader("Accept", "application/json")
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JSONObject json = JSONUtil.parseObj(responseBody);
                    
                    OAuth2UserInfoVO userInfo = new OAuth2UserInfoVO();
                    userInfo.setOauthId(json.getStr("id"));
                    userInfo.setEmail(json.getStr("email"));
                    userInfo.setAvatar(json.getStr("picture"));
                    userInfo.setDisplayName(json.getStr("name"));
                    userInfo.setProvider("google");
                    
                    // 从邮箱生成用户名
                    String email = userInfo.getEmail();
                    if (email != null && email.contains("@")) {
                        String username = email.substring(0, email.indexOf("@"));
                        userInfo.setUsername(username);
                        userInfo.setSuggestedUsername("google_" + username);
                    } else {
                        userInfo.setUsername("google_user_" + userInfo.getOauthId());
                        userInfo.setSuggestedUsername(userInfo.getUsername());
                    }
                    
                    return userInfo;
                }
            }
        } catch (IOException e) {
            log.error("Google获取用户信息失败", e);
        }
        return null;
    }
    
    @Override
    public String getProviderName() {
        return "Google";
    }
}