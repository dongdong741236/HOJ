# OAuth2 认证集成实施方案

## 一、系统分析总结

### 当前认证体系
- **框架**: Spring Boot + Apache Shiro + JWT
- **认证流程**: 用户名密码 -> MD5验证 -> JWT Token -> Redis缓存
- **前端**: Vue.js + Element UI
- **安全机制**: 登录失败限制、滑块验证、IP记录

### OAuth2集成可行性
**结论：完全可行** ✅
- JWT架构天然支持OAuth2集成
- 已有完善的用户系统可复用
- Redis可存储OAuth2 session信息

## 二、OAuth2 详细实施方案

### 1. 数据库设计

```sql
-- OAuth2绑定表
CREATE TABLE `user_oauth_bind` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `uid` varchar(36) NOT NULL COMMENT '用户UUID',
  `provider` varchar(20) NOT NULL COMMENT 'OAuth提供商: github/google/telegram',
  `oauth_id` varchar(255) NOT NULL COMMENT 'OAuth用户ID',
  `oauth_username` varchar(100) COMMENT 'OAuth用户名',
  `oauth_email` varchar(255) COMMENT 'OAuth邮箱',
  `oauth_avatar` varchar(500) COMMENT 'OAuth头像URL',
  `access_token` text COMMENT '访问令牌',
  `refresh_token` text COMMENT '刷新令牌',
  `token_expire_time` datetime COMMENT '令牌过期时间',
  `bind_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  `last_login_time` datetime COMMENT '最后登录时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_oauth_id` (`provider`, `oauth_id`),
  KEY `idx_uid` (`uid`),
  CONSTRAINT `fk_oauth_user` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OAuth2绑定表';

-- OAuth2配置表
CREATE TABLE `oauth_config` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `provider` varchar(20) NOT NULL COMMENT '提供商名称',
  `client_id` varchar(255) NOT NULL COMMENT '客户端ID',
  `client_secret` varchar(500) COMMENT '客户端密钥',
  `redirect_uri` varchar(500) NOT NULL COMMENT '重定向URI',
  `scope` varchar(255) COMMENT '权限范围',
  `auth_url` varchar(500) COMMENT '授权URL',
  `token_url` varchar(500) COMMENT '令牌URL',
  `user_info_url` varchar(500) COMMENT '用户信息URL',
  `enabled` tinyint(1) DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider` (`provider`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OAuth2配置表';
```

### 2. 后端实现方案

#### 2.1 添加Maven依赖
```xml
<!-- Spring Security OAuth2 Client -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-client</artifactId>
</dependency>

<!-- Google OAuth2 -->
<dependency>
    <groupId>com.google.api-client</groupId>
    <artifactId>google-api-client</artifactId>
    <version>1.35.2</version>
</dependency>

<!-- GitHub API -->
<dependency>
    <groupId>org.kohsuke</groupId>
    <artifactId>github-api</artifactId>
    <version>1.315</version>
</dependency>
```

#### 2.2 核心接口设计

##### OAuth2Controller
```java
@RestController
@RequestMapping("/api/oauth2")
public class OAuth2Controller {
    
    // 获取OAuth2登录URL
    @GetMapping("/authorize/{provider}")
    public CommonResult<String> getAuthorizeUrl(@PathVariable String provider);
    
    // OAuth2回调处理
    @GetMapping("/callback/{provider}")
    public CommonResult<UserInfoVO> callback(
        @PathVariable String provider,
        @RequestParam String code,
        @RequestParam(required = false) String state,
        HttpServletResponse response);
    
    // 绑定OAuth2账号
    @PostMapping("/bind/{provider}")
    @RequiresAuthentication
    public CommonResult<Void> bindOAuth(
        @PathVariable String provider,
        @RequestParam String code);
    
    // 解绑OAuth2账号
    @DeleteMapping("/unbind/{provider}")
    @RequiresAuthentication
    public CommonResult<Void> unbindOAuth(@PathVariable String provider);
    
    // 获取用户OAuth2绑定列表
    @GetMapping("/bindings")
    @RequiresAuthentication
    public CommonResult<List<OAuthBindVO>> getBindings();
}
```

##### OAuth2Service
```java
public interface OAuth2Service {
    // 获取授权URL
    String getAuthorizeUrl(String provider, String state);
    
    // 处理回调
    UserInfoVO handleCallback(String provider, String code, String state);
    
    // 绑定OAuth账号
    void bindOAuthAccount(String uid, String provider, String code);
    
    // 解绑OAuth账号
    void unbindOAuthAccount(String uid, String provider);
    
    // 获取OAuth用户信息
    OAuthUserInfo getOAuthUserInfo(String provider, String accessToken);
}
```

#### 2.3 各平台OAuth2实现

##### GitHub OAuth2
```java
@Component
public class GitHubOAuth2Provider implements OAuth2Provider {
    private static final String AUTH_URL = "https://github.com/login/oauth/authorize";
    private static final String TOKEN_URL = "https://github.com/login/oauth/access_token";
    private static final String USER_API = "https://api.github.com/user";
    
    @Override
    public OAuthUserInfo getUserInfo(String accessToken) {
        // 调用GitHub API获取用户信息
    }
}
```

##### Google OAuth2
```java
@Component
public class GoogleOAuth2Provider implements OAuth2Provider {
    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USER_API = "https://www.googleapis.com/oauth2/v2/userinfo";
    
    @Override
    public OAuthUserInfo getUserInfo(String accessToken) {
        // 调用Google API获取用户信息
    }
}
```

##### Telegram Login Widget
```java
@Component
public class TelegramLoginProvider implements OAuth2Provider {
    // Telegram使用特殊的登录Widget，不是标准OAuth2
    // 需要验证来自Telegram的数据签名
    
    public boolean verifyTelegramAuth(Map<String, String> params, String botToken) {
        // 验证Telegram数据签名
        String checkString = buildCheckString(params);
        String secretKey = sha256(botToken);
        String hash = hmacSha256(checkString, secretKey);
        return hash.equals(params.get("hash"));
    }
}
```

### 3. 前端实现方案

#### 3.1 登录组件修改
```vue
<template>
  <div class="oauth-login-section">
    <el-divider>{{ $t('m.Or_Login_With') }}</el-divider>
    
    <div class="oauth-buttons">
      <el-button 
        class="oauth-btn github" 
        @click="handleOAuth('github')"
        :loading="oauthLoading.github">
        <i class="fa fa-github"></i> GitHub
      </el-button>
      
      <el-button 
        class="oauth-btn google" 
        @click="handleOAuth('google')"
        :loading="oauthLoading.google">
        <i class="fa fa-google"></i> Google
      </el-button>
      
      <el-button 
        class="oauth-btn telegram" 
        @click="handleTelegramLogin"
        :loading="oauthLoading.telegram">
        <i class="fa fa-telegram"></i> Telegram
      </el-button>
    </div>
    
    <!-- Telegram Login Widget -->
    <div id="telegram-login-widget" v-show="showTelegramWidget"></div>
  </div>
</template>

<script>
export default {
  methods: {
    async handleOAuth(provider) {
      this.oauthLoading[provider] = true;
      try {
        const res = await api.getOAuthUrl(provider);
        window.location.href = res.data.authUrl;
      } catch (error) {
        this.$message.error('获取授权链接失败');
      } finally {
        this.oauthLoading[provider] = false;
      }
    },
    
    handleTelegramLogin() {
      // 初始化Telegram Login Widget
      window.TelegramLoginWidget = {
        dataOnauth: (user) => this.onTelegramAuth(user)
      };
      this.showTelegramWidget = true;
    }
  }
}
</script>
```

#### 3.2 OAuth2回调处理页面
```vue
<!-- OAuth2Callback.vue -->
<template>
  <div class="oauth-callback">
    <el-card>
      <div v-if="loading">
        <i class="el-icon-loading"></i>
        正在处理登录...
      </div>
      <div v-else-if="error">
        <el-alert type="error" :title="error" />
        <el-button @click="goToLogin">返回登录</el-button>
      </div>
      <div v-else>
        <el-alert type="success" title="登录成功" />
        <p>正在跳转...</p>
      </div>
    </el-card>
  </div>
</template>
```

### 4. 配置文件

#### application.yml
```yaml
oauth2:
  providers:
    github:
      enabled: true
      client-id: ${GITHUB_CLIENT_ID}
      client-secret: ${GITHUB_CLIENT_SECRET}
      redirect-uri: ${BASE_URL}/oauth2/callback/github
      scope: user:email
    google:
      enabled: true
      client-id: ${GOOGLE_CLIENT_ID}
      client-secret: ${GOOGLE_CLIENT_SECRET}
      redirect-uri: ${BASE_URL}/oauth2/callback/google
      scope: openid email profile
    telegram:
      enabled: true
      bot-token: ${TELEGRAM_BOT_TOKEN}
      bot-username: ${TELEGRAM_BOT_USERNAME}
```

### 5. 安全考虑

1. **状态参数防CSRF**: 使用state参数防止CSRF攻击
2. **Token安全存储**: AccessToken和RefreshToken需要加密存储
3. **绑定限制**: 一个OAuth账号只能绑定一个系统账号
4. **权限继承**: OAuth登录用户默认为普通用户角色
5. **首次登录**: 首次OAuth登录自动创建账号或要求绑定已有账号

### 6. 用户体验优化

1. **快速登录**: OAuth登录无需输入密码
2. **账号绑定**: 支持在个人中心绑定/解绑OAuth账号
3. **多平台支持**: 同时支持多个OAuth平台
4. **头像同步**: 可选是否同步OAuth平台头像
5. **错误处理**: 友好的错误提示和重试机制

## 三、实施步骤

1. **第一阶段**: 数据库表创建和实体类定义
2. **第二阶段**: 后端OAuth2服务实现
3. **第三阶段**: 前端登录界面改造
4. **第四阶段**: 测试和调试
5. **第五阶段**: 配置各平台OAuth应用
6. **第六阶段**: 部署上线

## 四、注意事项

1. 需要在GitHub、Google、Telegram分别注册OAuth应用
2. 生产环境需要配置正确的回调URL
3. 建议使用HTTPS保证安全性
4. 需要考虑OAuth服务不可用时的降级方案
5. 做好日志记录便于问题排查