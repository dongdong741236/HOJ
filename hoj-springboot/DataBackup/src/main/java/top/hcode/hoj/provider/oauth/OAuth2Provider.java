package top.hcode.hoj.provider.oauth;

import top.hcode.hoj.pojo.entity.user.OauthConfig;
import top.hcode.hoj.pojo.vo.OAuth2UserInfoVO;

/**
 * OAuth2提供商接口
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
public interface OAuth2Provider {
    
    /**
     * 获取授权URL
     * @param config OAuth配置
     * @param state 状态参数(防CSRF)
     * @param baseUrl 基础URL
     * @return 授权URL
     */
    String getAuthorizeUrl(OauthConfig config, String state, String baseUrl);
    
    /**
     * 获取访问令牌
     * @param config OAuth配置
     * @param code 授权码
     * @param baseUrl 基础URL
     * @return 访问令牌
     */
    String getAccessToken(OauthConfig config, String code, String baseUrl);
    
    /**
     * 获取用户信息
     * @param accessToken 访问令牌
     * @return 用户信息
     */
    OAuth2UserInfoVO getUserInfo(String accessToken);
    
    /**
     * 获取提供商名称
     * @return 提供商名称
     */
    String getProviderName();
}