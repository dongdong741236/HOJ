package top.hcode.hoj.pojo.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * OAuth2登录数据传输对象
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Data
@Accessors(chain = true)
public class OAuth2LoginDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @NotBlank(message = "授权码不能为空")
    private String code;
    
    private String state;
    
    private String provider;
    
    // Telegram特有字段
    private String telegramId;
    private String telegramUsername;
    private String telegramFirstName;
    private String telegramLastName;
    private String telegramPhotoUrl;
    private String telegramAuthDate;
    private String telegramHash;
}