package top.hcode.hoj.service.oj;

import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.OAuth2LoginDTO;
import top.hcode.hoj.pojo.vo.OAuth2BindVO;
import top.hcode.hoj.pojo.vo.OAuth2UserInfoVO;
import top.hcode.hoj.pojo.vo.UserInfoVO;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

/**
 * OAuth2认证服务接口
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
public interface OAuth2Service {
    
    /**
     * 获取OAuth2授权URL
     * @param provider OAuth提供商
     * @return 授权URL
     */
    CommonResult<Map<String, String>> getAuthorizeUrl(String provider);
    
    /**
     * OAuth2回调处理
     * @param provider OAuth提供商
     * @param loginDTO 登录信息
     * @param response HTTP响应
     * @param request HTTP请求
     * @return 用户信息
     */
    CommonResult<UserInfoVO> callback(String provider, OAuth2LoginDTO loginDTO, 
                                      HttpServletResponse response, HttpServletRequest request);
    
    /**
     * 绑定OAuth2账号
     * @param provider OAuth提供商
     * @param code 授权码
     * @return 操作结果
     */
    CommonResult<Void> bindOAuth(String provider, String code);
    
    /**
     * 解绑OAuth2账号
     * @param provider OAuth提供商
     * @return 操作结果
     */
    CommonResult<Void> unbindOAuth(String provider);
    
    /**
     * 获取用户的OAuth2绑定列表
     * @return 绑定列表
     */
    CommonResult<List<OAuth2BindVO>> getOAuthBindings();
    
    /**
     * 获取所有可用的OAuth2提供商
     * @return 提供商列表
     */
    CommonResult<List<OAuth2BindVO>> getAvailableProviders();
    
    /**
     * 处理Telegram登录
     * @param loginDTO Telegram登录信息
     * @param response HTTP响应
     * @param request HTTP请求
     * @return 用户信息
     */
    CommonResult<UserInfoVO> telegramCallback(OAuth2LoginDTO loginDTO, 
                                              HttpServletResponse response, HttpServletRequest request);
}