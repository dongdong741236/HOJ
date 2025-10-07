# OAuth2 登录功能配置指南

## 功能概述

已成功为HOJ系统添加了OAuth2第三方登录功能，支持以下平台：
- **GitHub** 登录
- **Google** 登录  
- **Telegram** 登录

## 技术实现

### 后端架构
- 基于现有的 **Apache Shiro** 框架（没有引入Spring Security）
- 使用 **JWT** 进行身份认证
- 手动实现OAuth2授权流程
- 使用OkHttp作为HTTP客户端

### 前端实现
- Vue.js + Element UI
- 在登录组件中添加OAuth2登录按钮
- 专门的OAuth2回调处理页面

## 配置步骤

### 1. 数据库配置

首先执行SQL脚本创建必要的数据表：

```bash
mysql -u root -p hoj < /workspace/sqlAndsetting/oauth2-tables.sql
```

### 2. GitHub OAuth配置

1. 访问 https://github.com/settings/developers
2. 点击 "New OAuth App"
3. 填写信息：
   - Application name: HOJ Online Judge
   - Homepage URL: https://your-domain.com
   - Authorization callback URL: https://your-domain.com/oauth2/callback/github
4. 创建后获取 Client ID 和 Client Secret

### 3. Google OAuth配置

1. 访问 https://console.cloud.google.com/
2. 创建新项目或选择现有项目
3. 启用 Google+ API
4. 创建OAuth 2.0客户端ID：
   - 应用类型：Web应用
   - 授权重定向URI：https://your-domain.com/oauth2/callback/google
5. 获取客户端ID和密钥

### 4. Telegram登录配置

1. 联系 @BotFather 创建新的Bot
2. 获取Bot Token
3. 设置域名白名单：`/setdomain`
4. 记录Bot Username和Token

### 5. 更新数据库配置

```sql
-- 更新GitHub配置
UPDATE oauth_config 
SET client_id = '你的GitHub Client ID',
    client_secret = '你的GitHub Client Secret'
WHERE provider = 'github';

-- 更新Google配置
UPDATE oauth_config 
SET client_id = '你的Google Client ID',
    client_secret = '你的Google Client Secret'
WHERE provider = 'google';

-- 更新Telegram配置（将Bot Token存储在client_secret字段）
UPDATE oauth_config 
SET client_id = '你的Bot Username',
    client_secret = '你的Bot Token'
WHERE provider = 'telegram';
```

### 6. 应用配置文件

在 `application.yml` 中添加：

```yaml
hoj:
  web:
    base-url: https://your-domain.com  # 你的网站地址

oauth2:
  enabled: true
```

## 使用说明

### 用户登录
1. 用户点击登录按钮打开登录弹窗
2. 在登录表单下方显示第三方登录按钮
3. 点击对应平台按钮跳转到授权页面
4. 授权成功后自动跳转回网站并完成登录

### 账号绑定
- 首次使用OAuth2登录会自动创建新账号
- 用户名格式：`平台前缀_原始用户名`（如：gh_username）
- 可在个人设置中绑定/解绑OAuth2账号

### 安全特性
- 使用state参数防止CSRF攻击
- Token加密存储
- 5分钟内有效的授权时间窗口
- 自动检测异地登录

## 文件结构

### 后端核心文件
```
/workspace/hoj-springboot/
├── DataBackup/src/main/java/top/hcode/hoj/
│   ├── controller/oj/OAuth2Controller.java          # OAuth2控制器
│   ├── service/oj/OAuth2Service.java               # OAuth2服务接口
│   ├── service/oj/impl/OAuth2ServiceImpl.java      # OAuth2服务实现
│   ├── manager/oj/OAuth2Manager.java               # OAuth2业务管理
│   ├── provider/oauth/
│   │   ├── OAuth2Provider.java                     # Provider接口
│   │   └── impl/
│   │       ├── GitHubOAuth2Provider.java          # GitHub实现
│   │       ├── GoogleOAuth2Provider.java          # Google实现
│   │       └── TelegramOAuth2Provider.java        # Telegram实现
│   ├── mapper/
│   │   ├── UserOauthBindMapper.java               # OAuth绑定Mapper
│   │   └── OauthConfigMapper.java                 # OAuth配置Mapper
│   └── pojo/
│       ├── entity/user/
│       │   ├── UserOauthBind.java                 # OAuth绑定实体
│       │   └── OauthConfig.java                   # OAuth配置实体
│       ├── dto/OAuth2LoginDTO.java                # OAuth登录DTO
│       └── vo/
│           ├── OAuth2BindVO.java                  # OAuth绑定VO
│           └── OAuth2UserInfoVO.java              # OAuth用户信息VO
```

### 前端核心文件
```
/workspace/hoj-vue/src/
├── components/oj/common/Login.vue                  # 登录组件(已添加OAuth2按钮)
├── views/oj/OAuth2Callback.vue                    # OAuth2回调页面
├── router/ojRoutes.js                             # 路由配置
└── common/api.js                                  # API接口定义
```

### 数据库文件
```
/workspace/sqlAndsetting/
└── oauth2-tables.sql                              # OAuth2数据表SQL
```

## 测试检查清单

- [ ] GitHub登录测试
- [ ] Google登录测试  
- [ ] Telegram登录测试
- [ ] 新用户自动注册
- [ ] 已有用户绑定
- [ ] 账号解绑功能
- [ ] 异常情况处理
- [ ] 移动端兼容性

## 注意事项

1. **HTTPS要求**：OAuth2要求使用HTTPS，开发环境可使用localhost
2. **回调URL**：确保回调URL与OAuth应用配置完全一致
3. **密钥安全**：不要将Client Secret提交到代码仓库
4. **Token过期**：定期更新OAuth token避免过期
5. **用户隐私**：遵守GDPR等隐私法规

## 故障排查

### 常见问题

1. **"获取授权链接失败"**
   - 检查OAuth配置是否正确
   - 确认provider已启用

2. **"回调处理失败"**
   - 检查回调URL是否正确
   - 验证Client Secret是否正确

3. **"用户信息获取失败"**
   - 检查网络连接
   - 确认OAuth scope权限

## 扩展功能

未来可以添加的功能：
- 更多OAuth2平台（Facebook、微信、QQ等）
- OAuth2账号合并
- 社交登录分析统计
- 单点登录(SSO)支持

## 维护指南

- 定期更新OAuth2依赖库
- 监控OAuth2登录日志
- 备份OAuth配置信息
- 及时处理安全漏洞

---

**文档版本**: 1.0.0  
**更新日期**: 2024-01-10  
**作者**: HOJ Development Team