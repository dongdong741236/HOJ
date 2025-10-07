-- OAuth2认证相关数据表
-- 用于支持GitHub、Google、Telegram等第三方登录

-- OAuth2绑定表
DROP TABLE IF EXISTS `user_oauth_bind`;
CREATE TABLE `user_oauth_bind` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` varchar(36) NOT NULL COMMENT '用户UUID，关联user_info表',
  `provider` varchar(20) NOT NULL COMMENT 'OAuth提供商: github/google/telegram',
  `oauth_id` varchar(255) NOT NULL COMMENT 'OAuth平台的用户唯一标识',
  `oauth_username` varchar(100) DEFAULT NULL COMMENT 'OAuth平台的用户名',
  `oauth_email` varchar(255) DEFAULT NULL COMMENT 'OAuth平台的邮箱',
  `oauth_avatar` varchar(500) DEFAULT NULL COMMENT 'OAuth平台的头像URL',
  `access_token` text DEFAULT NULL COMMENT '访问令牌(加密存储)',
  `refresh_token` text DEFAULT NULL COMMENT '刷新令牌(加密存储)',
  `token_expire_time` datetime DEFAULT NULL COMMENT '令牌过期时间',
  `bind_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `extra_info` json DEFAULT NULL COMMENT '额外信息JSON',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_oauth_id` (`provider`, `oauth_id`) COMMENT '防止重复绑定',
  UNIQUE KEY `uk_uid_provider` (`uid`, `provider`) COMMENT '一个用户在一个平台只能绑定一个账号',
  KEY `idx_uid` (`uid`),
  KEY `idx_last_login` (`last_login_time`),
  CONSTRAINT `fk_oauth_user` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2账号绑定表';

-- OAuth2配置表
DROP TABLE IF EXISTS `oauth_config`;
CREATE TABLE `oauth_config` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `provider` varchar(20) NOT NULL COMMENT '提供商标识: github/google/telegram',
  `provider_name` varchar(50) NOT NULL COMMENT '提供商显示名称',
  `client_id` varchar(500) DEFAULT NULL COMMENT '客户端ID(加密存储)',
  `client_secret` varchar(500) DEFAULT NULL COMMENT '客户端密钥(加密存储)',
  `redirect_uri` varchar(500) NOT NULL COMMENT '回调URI',
  `scope` varchar(500) DEFAULT NULL COMMENT '权限范围',
  `auth_url` varchar(500) DEFAULT NULL COMMENT '授权URL',
  `token_url` varchar(500) DEFAULT NULL COMMENT '获取令牌URL',
  `user_info_url` varchar(500) DEFAULT NULL COMMENT '获取用户信息URL',
  `icon_class` varchar(50) DEFAULT NULL COMMENT '图标CSS类名',
  `button_color` varchar(20) DEFAULT NULL COMMENT '按钮颜色',
  `enabled` tinyint(1) DEFAULT 1 COMMENT '是否启用: 0-禁用, 1-启用',
  `sort_order` int(11) DEFAULT 0 COMMENT '排序顺序',
  `extra_config` json DEFAULT NULL COMMENT '额外配置JSON',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider` (`provider`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2配置表';

-- 插入默认OAuth2配置
INSERT INTO `oauth_config` (`provider`, `provider_name`, `redirect_uri`, `scope`, `auth_url`, `token_url`, `user_info_url`, `icon_class`, `button_color`, `enabled`, `sort_order`) VALUES
('github', 'GitHub', '/api/oauth2/callback/github', 'user:email', 'https://github.com/login/oauth/authorize', 'https://github.com/login/oauth/access_token', 'https://api.github.com/user', 'fa fa-github', '#24292e', 1, 1),
('google', 'Google', '/api/oauth2/callback/google', 'openid email profile', 'https://accounts.google.com/o/oauth2/v2/auth', 'https://oauth2.googleapis.com/token', 'https://www.googleapis.com/oauth2/v2/userinfo', 'fa fa-google', '#4285f4', 1, 2),
('telegram', 'Telegram', '/api/oauth2/callback/telegram', NULL, NULL, NULL, NULL, 'fa fa-telegram', '#0088cc', 1, 3);

-- OAuth2登录日志表
DROP TABLE IF EXISTS `oauth_login_log`;
CREATE TABLE `oauth_login_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` varchar(36) DEFAULT NULL COMMENT '用户UUID',
  `provider` varchar(20) NOT NULL COMMENT 'OAuth提供商',
  `oauth_id` varchar(255) DEFAULT NULL COMMENT 'OAuth用户ID',
  `action` varchar(20) NOT NULL COMMENT '操作: login/bind/unbind/failed',
  `ip` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `user_agent` text DEFAULT NULL COMMENT '用户代理',
  `error_msg` text DEFAULT NULL COMMENT '错误信息',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`),
  KEY `idx_provider` (`provider`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2登录日志表';

-- 添加索引优化查询性能
CREATE INDEX idx_oauth_provider_enabled ON oauth_config(provider, enabled);
CREATE INDEX idx_oauth_bind_provider ON user_oauth_bind(provider, bind_time);