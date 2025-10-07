package top.hcode.hoj.controller.oj;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.OAuth2LoginDTO;
import top.hcode.hoj.pojo.vo.OAuth2BindVO;
import top.hcode.hoj.pojo.vo.UserInfoVO;
import top.hcode.hoj.service.oj.OAuth2Service;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

/**
 * OAuth2认证控制器
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 * @Description: 处理OAuth2登录、绑定、解绑等操作
 */
@Api(tags = "OAuth2认证模块")
@RestController
@RequestMapping("/api/oauth2")
public class OAuth2Controller {
    
    @Autowired
    private OAuth2Service oAuth2Service;
    
    /**
     * 获取OAuth2授权URL
     * @param provider OAuth提供商(github/google/telegram)
     * @return 授权URL和相关信息
     */
    @ApiOperation(value = "获取OAuth2授权URL")
    @GetMapping("/authorize/{provider}")
    @AnonApi
    public CommonResult<Map<String, String>> getAuthorizeUrl(@PathVariable String provider) {
        return oAuth2Service.getAuthorizeUrl(provider);
    }
    
    /**
     * OAuth2回调处理
     * @param provider OAuth提供商
     * @param code 授权码
     * @param state 状态码(防CSRF)
     * @param response HTTP响应
     * @param request HTTP请求
     * @return 用户信息和JWT token
     */
    @ApiOperation(value = "OAuth2回调处理")
    @GetMapping("/callback/{provider}")
    @AnonApi
    public CommonResult<UserInfoVO> callback(@PathVariable String provider,
                                            @RequestParam String code,
                                            @RequestParam(required = false) String state,
                                            HttpServletResponse response,
                                            HttpServletRequest request) {
        OAuth2LoginDTO loginDTO = new OAuth2LoginDTO()
                .setCode(code)
                .setState(state)
                .setProvider(provider);
        return oAuth2Service.callback(provider, loginDTO, response, request);
    }
    
    /**
     * Telegram登录回调(特殊处理)
     * @param loginDTO Telegram登录信息
     * @param response HTTP响应
     * @param request HTTP请求
     * @return 用户信息和JWT token
     */
    @ApiOperation(value = "Telegram登录处理")
    @PostMapping("/telegram/callback")
    @AnonApi
    public CommonResult<UserInfoVO> telegramCallback(@RequestBody @Validated OAuth2LoginDTO loginDTO,
                                                     HttpServletResponse response,
                                                     HttpServletRequest request) {
        return oAuth2Service.telegramCallback(loginDTO, response, request);
    }
    
    /**
     * 绑定OAuth2账号
     * @param provider OAuth提供商
     * @param code 授权码
     * @return 操作结果
     */
    @ApiOperation(value = "绑定OAuth2账号")
    @PostMapping("/bind/{provider}")
    @RequiresAuthentication
    public CommonResult<Void> bindOAuth(@PathVariable String provider,
                                        @RequestParam String code) {
        return oAuth2Service.bindOAuth(provider, code);
    }
    
    /**
     * 解绑OAuth2账号
     * @param provider OAuth提供商
     * @return 操作结果
     */
    @ApiOperation(value = "解绑OAuth2账号")
    @DeleteMapping("/unbind/{provider}")
    @RequiresAuthentication
    public CommonResult<Void> unbindOAuth(@PathVariable String provider) {
        return oAuth2Service.unbindOAuth(provider);
    }
    
    /**
     * 获取用户的OAuth2绑定列表
     * @return 绑定列表
     */
    @ApiOperation(value = "获取OAuth2绑定列表")
    @GetMapping("/bindings")
    @RequiresAuthentication
    public CommonResult<List<OAuth2BindVO>> getOAuthBindings() {
        return oAuth2Service.getOAuthBindings();
    }
    
    /**
     * 获取所有可用的OAuth2提供商
     * @return 提供商列表
     */
    @ApiOperation(value = "获取可用的OAuth2提供商")
    @GetMapping("/providers")
    @AnonApi
    public CommonResult<List<OAuth2BindVO>> getAvailableProviders() {
        return oAuth2Service.getAvailableProviders();
    }
}