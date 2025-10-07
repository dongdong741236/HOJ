package top.hcode.hoj.pojo.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * OAuth2绑定信息视图对象
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Data
@Accessors(chain = true)
@ApiModel(value = "OAuth2绑定信息", description = "用户OAuth2账号绑定信息")
public class OAuth2BindVO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty(value = "OAuth提供商: github/google/telegram")
    private String provider;
    
    @ApiModelProperty(value = "提供商显示名称")
    private String providerName;
    
    @ApiModelProperty(value = "OAuth用户名")
    private String oauthUsername;
    
    @ApiModelProperty(value = "OAuth邮箱")
    private String oauthEmail;
    
    @ApiModelProperty(value = "OAuth头像")
    private String oauthAvatar;
    
    @ApiModelProperty(value = "绑定时间")
    private Date bindTime;
    
    @ApiModelProperty(value = "最后登录时间")
    private Date lastLoginTime;
    
    @ApiModelProperty(value = "是否已绑定")
    private Boolean isBind;
    
    @ApiModelProperty(value = "图标CSS类名")
    private String iconClass;
    
    @ApiModelProperty(value = "按钮颜色")
    private String buttonColor;
}