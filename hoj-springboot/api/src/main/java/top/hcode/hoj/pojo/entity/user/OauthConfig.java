package top.hcode.hoj.pojo.entity.user;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * OAuth2配置实体类
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("oauth_config")
@ApiModel(value = "OauthConfig对象", description = "OAuth2配置表")
public class OauthConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty(value = "主键ID")
    private Integer id;

    @ApiModelProperty(value = "提供商标识: github/google/telegram")
    private String provider;

    @ApiModelProperty(value = "提供商显示名称")
    private String providerName;

    @ApiModelProperty(value = "客户端ID(加密存储)")
    private String clientId;

    @ApiModelProperty(value = "客户端密钥(加密存储)")
    private String clientSecret;

    @ApiModelProperty(value = "回调URI")
    private String redirectUri;

    @ApiModelProperty(value = "权限范围")
    private String scope;

    @ApiModelProperty(value = "授权URL")
    private String authUrl;

    @ApiModelProperty(value = "获取令牌URL")
    private String tokenUrl;

    @ApiModelProperty(value = "获取用户信息URL")
    private String userInfoUrl;

    @ApiModelProperty(value = "图标CSS类名")
    private String iconClass;

    @ApiModelProperty(value = "按钮颜色")
    private String buttonColor;

    @ApiModelProperty(value = "是否启用: 0-禁用, 1-启用")
    private Boolean enabled;

    @ApiModelProperty(value = "排序顺序")
    private Integer sortOrder;

    @ApiModelProperty(value = "额外配置JSON")
    private String extraConfig;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}