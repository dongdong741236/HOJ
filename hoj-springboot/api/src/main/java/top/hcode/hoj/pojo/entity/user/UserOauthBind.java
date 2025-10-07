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
 * OAuth2账号绑定实体类
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("user_oauth_bind")
@ApiModel(value = "UserOauthBind对象", description = "OAuth2账号绑定表")
public class UserOauthBind implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "用户UUID")
    private String uid;

    @ApiModelProperty(value = "OAuth提供商: github/google/telegram")
    private String provider;

    @ApiModelProperty(value = "OAuth平台的用户唯一标识")
    private String oauthId;

    @ApiModelProperty(value = "OAuth平台的用户名")
    private String oauthUsername;

    @ApiModelProperty(value = "OAuth平台的邮箱")
    private String oauthEmail;

    @ApiModelProperty(value = "OAuth平台的头像URL")
    private String oauthAvatar;

    @ApiModelProperty(value = "访问令牌(加密存储)")
    private String accessToken;

    @ApiModelProperty(value = "刷新令牌(加密存储)")
    private String refreshToken;

    @ApiModelProperty(value = "令牌过期时间")
    private Date tokenExpireTime;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty(value = "绑定时间")
    private Date bindTime;

    @ApiModelProperty(value = "最后登录时间")
    private Date lastLoginTime;

    @ApiModelProperty(value = "额外信息JSON")
    private String extraInfo;
}