package top.hcode.hoj.service.oj.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.manager.oj.OAuth2Manager;
import top.hcode.hoj.pojo.dto.OAuth2LoginDTO;
import top.hcode.hoj.pojo.vo.OAuth2BindVO;
import top.hcode.hoj.pojo.vo.UserInfoVO;
import top.hcode.hoj.service.oj.OAuth2Service;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

/**
 * OAuth2认证服务实现
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Service
public class OAuth2ServiceImpl implements OAuth2Service {
    
    @Autowired
    private OAuth2Manager oAuth2Manager;
    
    @Override
    public CommonResult<Map<String, String>> getAuthorizeUrl(String provider) {
        try {
            Map<String, String> result = oAuth2Manager.getAuthorizeUrl(provider);
            return CommonResult.successResponse(result);
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (Exception e) {
            return CommonResult.errorResponse("获取授权URL失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<UserInfoVO> callback(String provider, OAuth2LoginDTO loginDTO, 
                                            HttpServletResponse response, HttpServletRequest request) {
        try {
            UserInfoVO userInfo = oAuth2Manager.handleCallback(provider, loginDTO.getCode(), 
                    loginDTO.getState(), request, response);
            return CommonResult.successResponse(userInfo, "登录成功");
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        } catch (Exception e) {
            return CommonResult.errorResponse("OAuth2登录失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<UserInfoVO> telegramCallback(OAuth2LoginDTO loginDTO, 
                                                    HttpServletResponse response, HttpServletRequest request) {
        try {
            UserInfoVO userInfo = oAuth2Manager.handleTelegramCallback(loginDTO, request, response);
            return CommonResult.successResponse(userInfo, "Telegram登录成功");
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        } catch (Exception e) {
            return CommonResult.errorResponse("Telegram登录失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<Void> bindOAuth(String provider, String code) {
        try {
            oAuth2Manager.bindOAuth(provider, code);
            return CommonResult.successResponse(null, "绑定成功");
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (Exception e) {
            return CommonResult.errorResponse("绑定失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<Void> unbindOAuth(String provider) {
        try {
            oAuth2Manager.unbindOAuth(provider);
            return CommonResult.successResponse(null, "解绑成功");
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (Exception e) {
            return CommonResult.errorResponse("解绑失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<List<OAuth2BindVO>> getOAuthBindings() {
        try {
            List<OAuth2BindVO> bindings = oAuth2Manager.getUserOAuthBindings();
            return CommonResult.successResponse(bindings);
        } catch (Exception e) {
            return CommonResult.errorResponse("获取绑定列表失败: " + e.getMessage());
        }
    }
    
    @Override
    public CommonResult<List<OAuth2BindVO>> getAvailableProviders() {
        try {
            List<OAuth2BindVO> providers = oAuth2Manager.getAvailableProviders();
            return CommonResult.successResponse(providers);
        } catch (Exception e) {
            return CommonResult.errorResponse("获取OAuth2提供商列表失败: " + e.getMessage());
        }
    }
}