package top.hcode.hoj.provider.oauth.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import top.hcode.hoj.pojo.entity.user.OauthConfig;
import top.hcode.hoj.pojo.vo.OAuth2UserInfoVO;
import top.hcode.hoj.provider.oauth.OAuth2Provider;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Telegram登录提供商实现
 * 注意：Telegram使用的是Login Widget而不是标准OAuth2
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Slf4j
@Component("telegramOAuth2Provider")
public class TelegramOAuth2Provider implements OAuth2Provider {
    
    @Value("${oauth2.telegram.bot-token:}")
    private String botToken;
    
    @Override
    public String getAuthorizeUrl(OauthConfig config, String state, String baseUrl) {
        // Telegram不使用重定向URL，而是使用Login Widget
        // 返回空值，前端会使用Telegram Login Widget
        return null;
    }
    
    @Override
    public String getAccessToken(OauthConfig config, String code, String baseUrl) {
        // Telegram不使用访问令牌机制
        return "telegram_no_token";
    }
    
    @Override
    public OAuth2UserInfoVO getUserInfo(String accessToken) {
        // Telegram的用户信息通过Widget回调直接获取，不需要额外请求
        return null;
    }
    
    /**
     * 验证Telegram登录数据
     * @param authData Telegram返回的认证数据
     * @param botToken Bot Token用于验证
     * @return 是否验证成功
     */
    public boolean verifyTelegramAuth(Map<String, String> authData, String botToken) {
        if (authData == null || authData.isEmpty()) {
            return false;
        }
        
        String receivedHash = authData.get("hash");
        if (StrUtil.isBlank(receivedHash)) {
            return false;
        }
        
        // 检查auth_date是否过期（5分钟内有效）
        String authDateStr = authData.get("auth_date");
        if (authDateStr != null) {
            try {
                long authDate = Long.parseLong(authDateStr);
                long currentTime = System.currentTimeMillis() / 1000;
                if (currentTime - authDate > 300) { // 5分钟
                    log.warn("Telegram认证数据已过期");
                    return false;
                }
            } catch (NumberFormatException e) {
                log.error("解析auth_date失败", e);
                return false;
            }
        }
        
        // 构建验证字符串
        String checkString = buildCheckString(authData);
        
        // 计算hash
        String calculatedHash = calculateHash(checkString, botToken);
        
        // 比较hash
        return receivedHash.equals(calculatedHash);
    }
    
    /**
     * 从Telegram认证数据构建用户信息
     * @param authData Telegram认证数据
     * @return OAuth2用户信息
     */
    public OAuth2UserInfoVO buildUserInfoFromTelegram(Map<String, String> authData) {
        OAuth2UserInfoVO userInfo = new OAuth2UserInfoVO();
        
        userInfo.setOauthId(authData.get("id"));
        userInfo.setUsername(authData.get("username"));
        
        // 构建显示名称
        String firstName = authData.get("first_name");
        String lastName = authData.get("last_name");
        String displayName = firstName;
        if (StrUtil.isNotBlank(lastName)) {
            displayName += " " + lastName;
        }
        userInfo.setDisplayName(displayName);
        
        // Telegram不提供邮箱
        userInfo.setEmail(null);
        
        // 头像URL
        String photoUrl = authData.get("photo_url");
        userInfo.setAvatar(photoUrl);
        
        userInfo.setProvider("telegram");
        
        // 生成建议的用户名
        if (StrUtil.isNotBlank(userInfo.getUsername())) {
            userInfo.setSuggestedUsername("tg_" + userInfo.getUsername());
        } else {
            userInfo.setSuggestedUsername("tg_user_" + userInfo.getOauthId());
        }
        
        return userInfo;
    }
    
    /**
     * 构建检查字符串
     */
    private String buildCheckString(Map<String, String> authData) {
        // 排序并过滤掉hash字段
        TreeMap<String, String> sortedData = new TreeMap<>(authData);
        sortedData.remove("hash");
        
        // 构建字符串
        return sortedData.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n"));
    }
    
    /**
     * 计算hash值
     */
    private String calculateHash(String data, String botToken) {
        try {
            // 使用SHA256计算bot token的hash作为密钥
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] key = sha256.digest(botToken.getBytes(StandardCharsets.UTF_8));
            
            // 使用HMAC-SHA256计算数据的hash
            Mac hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(key, "HmacSHA256");
            hmac.init(secretKey);
            byte[] hash = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            
            // 转换为16进制字符串
            StringBuilder result = new StringBuilder();
            for (byte b : hash) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("计算Telegram hash失败", e);
            return null;
        }
    }
    
    @Override
    public String getProviderName() {
        return "Telegram";
    }
}