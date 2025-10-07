package top.hcode.hoj.pojo.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * OAuth2用户信息视图对象
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Data
@Accessors(chain = true)
@ApiModel(value = "OAuth2用户信息", description = "OAuth2平台返回的用户信息")
public class OAuth2UserInfoVO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty(value = "OAuth平台用户ID")
    private String oauthId;
    
    @ApiModelProperty(value = "用户名")
    private String username;
    
    @ApiModelProperty(value = "邮箱")
    private String email;
    
    @ApiModelProperty(value = "头像URL")
    private String avatar;
    
    @ApiModelProperty(value = "显示名称")
    private String displayName;
    
    @ApiModelProperty(value = "个人主页")
    private String profileUrl;
    
    @ApiModelProperty(value = "OAuth提供商")
    private String provider;
    
    @ApiModelProperty(value = "是否需要绑定")
    private Boolean needBind;
    
    @ApiModelProperty(value = "推荐的用户名")
    private String suggestedUsername;
}