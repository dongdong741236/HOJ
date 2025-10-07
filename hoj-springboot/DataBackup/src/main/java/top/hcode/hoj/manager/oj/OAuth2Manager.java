package top.hcode.hoj.manager.oj;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.dao.user.SessionEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.dao.user.UserRecordEntityService;
import top.hcode.hoj.dao.user.UserRoleEntityService;
import top.hcode.hoj.mapper.OauthConfigMapper;
import top.hcode.hoj.mapper.UserOauthBindMapper;
import top.hcode.hoj.pojo.dto.OAuth2LoginDTO;
import top.hcode.hoj.pojo.entity.user.*;
import top.hcode.hoj.pojo.vo.OAuth2BindVO;
import top.hcode.hoj.pojo.vo.OAuth2UserInfoVO;
import top.hcode.hoj.pojo.vo.UserInfoVO;
import top.hcode.hoj.pojo.vo.UserRolesVO;
import top.hcode.hoj.provider.oauth.OAuth2Provider;
import top.hcode.hoj.provider.oauth.impl.GitHubOAuth2Provider;
import top.hcode.hoj.provider.oauth.impl.GoogleOAuth2Provider;
import top.hcode.hoj.provider.oauth.impl.TelegramOAuth2Provider;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.IpUtils;
import top.hcode.hoj.utils.JwtUtils;
import top.hcode.hoj.utils.RedisUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.*;
import java.util.stream.Collectors;

/**
 * OAuth2认证管理器
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Slf4j
@Component
public class OAuth2Manager {
    
    @Resource
    private UserOauthBindMapper userOauthBindMapper;
    
    @Resource
    private OauthConfigMapper oauthConfigMapper;
    
    @Resource
    private UserInfoEntityService userInfoEntityService;
    
    @Resource
    private UserRoleEntityService userRoleEntityService;
    
    @Resource
    private UserRecordEntityService userRecordEntityService;
    
    @Resource
    private SessionEntityService sessionEntityService;
    
    @Resource
    private RedisUtils redisUtils;
    
    @Resource
    private JwtUtils jwtUtils;
    
    @Value("${hoj.web.base-url:http://localhost}")
    private String baseUrl;
    
    private Map<String, OAuth2Provider> providers = new HashMap<>();
    
    @Autowired
    private GitHubOAuth2Provider gitHubOAuth2Provider;
    
    @Autowired
    private GoogleOAuth2Provider googleOAuth2Provider;
    
    @Autowired
    private TelegramOAuth2Provider telegramOAuth2Provider;
    
    @PostConstruct
    public void init() {
        // 初始化OAuth2提供商
        providers.put("github", gitHubOAuth2Provider);
        providers.put("google", googleOAuth2Provider);
        providers.put("telegram", telegramOAuth2Provider);
    }
    
    /**
     * 获取OAuth2授权URL
     */
    public Map<String, String> getAuthorizeUrl(String provider) throws StatusFailException {
        // 验证provider是否有效
        OauthConfig config = getOAuthConfig(provider);
        if (config == null || !config.getEnabled()) {
            throw new StatusFailException("该OAuth2登录方式未启用");
        }
        
        OAuth2Provider oAuth2Provider = providers.get(provider.toLowerCase());
        if (oAuth2Provider == null) {
            throw new StatusFailException("不支持的OAuth2提供商: " + provider);
        }
        
        // 生成state参数防止CSRF攻击
        String state = IdUtil.simpleUUID();
        redisUtils.set("oauth2:state:" + state, provider, 600); // 10分钟有效
        
        Map<String, String> result = new HashMap<>();
        result.put("authUrl", oAuth2Provider.getAuthorizeUrl(config, state, baseUrl));
        result.put("state", state);
        result.put("provider", provider);
        
        return result;
    }
    
    /**
     * 处理OAuth2回调
     */
    @Transactional(rollbackFor = Exception.class)
    public UserInfoVO handleCallback(String provider, String code, String state,
                                     HttpServletRequest request, HttpServletResponse response) 
            throws StatusFailException, StatusForbiddenException {
        
        // 验证state防止CSRF攻击
        if (StrUtil.isNotBlank(state)) {
            String cachedProvider = (String) redisUtils.get("oauth2:state:" + state);
            if (cachedProvider == null || !cachedProvider.equals(provider)) {
                throw new StatusForbiddenException("无效的state参数");
            }
            redisUtils.del("oauth2:state:" + state);
        }
        
        OauthConfig config = getOAuthConfig(provider);
        if (config == null || !config.getEnabled()) {
            throw new StatusFailException("该OAuth2登录方式未启用");
        }
        
        OAuth2Provider oAuth2Provider = providers.get(provider.toLowerCase());
        if (oAuth2Provider == null) {
            throw new StatusFailException("不支持的OAuth2提供商: " + provider);
        }
        
        // 获取访问令牌
        String accessToken = oAuth2Provider.getAccessToken(config, code, baseUrl);
        if (StrUtil.isBlank(accessToken)) {
            throw new StatusFailException("获取访问令牌失败");
        }
        
        // 获取OAuth2用户信息
        OAuth2UserInfoVO oauthUser = oAuth2Provider.getUserInfo(accessToken);
        if (oauthUser == null || StrUtil.isBlank(oauthUser.getOauthId())) {
            throw new StatusFailException("获取用户信息失败");
        }
        
        // 查找是否已绑定
        QueryWrapper<UserOauthBind> bindWrapper = new QueryWrapper<>();
        bindWrapper.eq("provider", provider)
                   .eq("oauth_id", oauthUser.getOauthId());
        UserOauthBind oauthBind = userOauthBindMapper.selectOne(bindWrapper);
        
        UserInfo userInfo;
        boolean isNewUser = false;
        
        if (oauthBind != null) {
            // 已绑定，直接登录
            userInfo = userInfoEntityService.getById(oauthBind.getUid());
            if (userInfo == null) {
                throw new StatusFailException("用户信息不存在");
            }
            
            // 更新最后登录时间
            oauthBind.setLastLoginTime(new Date());
            oauthBind.setAccessToken(accessToken); // 更新token
            userOauthBindMapper.updateById(oauthBind);
        } else {
            // 未绑定，创建新用户或绑定已有用户
            userInfo = createOrBindUser(provider, oauthUser, accessToken);
            isNewUser = true;
        }
        
        // 检查用户状态
        if (userInfo.getStatus() != 0) {
            throw new StatusFailException("该账户已被封禁，请联系管理员进行处理！");
        }
        
        // 生成JWT token
        String jwt = jwtUtils.generateToken(userInfo.getUuid());
        response.setHeader("Authorization", jwt);
        response.setHeader("Access-Control-Expose-Headers", "Authorization");
        
        // 记录会话
        sessionEntityService.save(new Session()
                .setUid(userInfo.getUuid())
                .setIp(IpUtils.getUserIpAddr(request))
                .setUserAgent(request.getHeader("User-Agent")));
        
        // 异步检查是否异地登录
        sessionEntityService.checkRemoteLogin(userInfo.getUuid());
        
        // 构建返回信息
        UserInfoVO userInfoVO = buildUserInfoVO(userInfo);
        userInfoVO.setOauth2Login(true);
        userInfoVO.setOauth2Provider(provider);
        
        return userInfoVO;
    }
    
    /**
     * 创建或绑定用户
     */
    private UserInfo createOrBindUser(String provider, OAuth2UserInfoVO oauthUser, String accessToken) 
            throws StatusFailException {
        
        // 生成唯一用户名
        String username = generateUniqueUsername(oauthUser);
        
        // 创建新用户
        UserInfo userInfo = new UserInfo();
        userInfo.setUuid(IdUtil.simpleUUID());
        userInfo.setUsername(username);
        userInfo.setPassword(SecureUtil.md5(RandomUtil.randomString(32))); // 随机密码
        userInfo.setEmail(oauthUser.getEmail() != null ? oauthUser.getEmail() : username + "@oauth.local");
        userInfo.setNickname(oauthUser.getDisplayName());
        userInfo.setAvatar(oauthUser.getAvatar());
        userInfo.setStatus(0);
        userInfo.setGmtCreate(new Date());
        userInfo.setGmtModified(new Date());
        
        boolean saveResult = userInfoEntityService.save(userInfo);
        if (!saveResult) {
            throw new StatusFailException("创建用户失败");
        }
        
        // 设置默认角色
        UserRole userRole = new UserRole();
        userRole.setUid(userInfo.getUuid());
        userRole.setRoleId(1002L); // 默认用户角色
        userRoleEntityService.save(userRole);
        
        // 创建用户记录
        UserRecord userRecord = new UserRecord();
        userRecord.setUid(userInfo.getUuid());
        userRecordEntityService.save(userRecord);
        
        // 创建OAuth绑定
        UserOauthBind oauthBind = new UserOauthBind();
        oauthBind.setUid(userInfo.getUuid());
        oauthBind.setProvider(provider);
        oauthBind.setOauthId(oauthUser.getOauthId());
        oauthBind.setOauthUsername(oauthUser.getUsername());
        oauthBind.setOauthEmail(oauthUser.getEmail());
        oauthBind.setOauthAvatar(oauthUser.getAvatar());
        oauthBind.setAccessToken(accessToken);
        oauthBind.setBindTime(new Date());
        oauthBind.setLastLoginTime(new Date());
        userOauthBindMapper.insert(oauthBind);
        
        return userInfo;
    }
    
    /**
     * 生成唯一用户名
     */
    private String generateUniqueUsername(OAuth2UserInfoVO oauthUser) {
        String baseUsername = oauthUser.getSuggestedUsername();
        if (StrUtil.isBlank(baseUsername)) {
            baseUsername = "oauth_" + RandomUtil.randomString(8);
        }
        
        // 确保用户名唯一
        String username = baseUsername;
        int suffix = 1;
        while (userInfoEntityService.count(new QueryWrapper<UserInfo>().eq("username", username)) > 0) {
            username = baseUsername + "_" + suffix++;
        }
        
        return username;
    }
    
    /**
     * 绑定OAuth2账号
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindOAuth(String provider, String code) throws StatusFailException {
        AccountProfile userRolesVo = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        if (userRolesVo == null) {
            throw new StatusFailException("请先登录");
        }
        
        // 检查是否已绑定
        QueryWrapper<UserOauthBind> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", userRolesVo.getUid())
               .eq("provider", provider);
        if (userOauthBindMapper.selectCount(wrapper) > 0) {
            throw new StatusFailException("您已绑定该平台账号");
        }
        
        OauthConfig config = getOAuthConfig(provider);
        OAuth2Provider oAuth2Provider = providers.get(provider.toLowerCase());
        
        // 获取OAuth用户信息
        String accessToken = oAuth2Provider.getAccessToken(config, code, baseUrl);
        OAuth2UserInfoVO oauthUser = oAuth2Provider.getUserInfo(accessToken);
        
        // 检查该OAuth账号是否已被其他用户绑定
        wrapper = new QueryWrapper<>();
        wrapper.eq("provider", provider)
               .eq("oauth_id", oauthUser.getOauthId());
        if (userOauthBindMapper.selectCount(wrapper) > 0) {
            throw new StatusFailException("该账号已被其他用户绑定");
        }
        
        // 创建绑定
        UserOauthBind bind = new UserOauthBind();
        bind.setUid(userRolesVo.getUid());
        bind.setProvider(provider);
        bind.setOauthId(oauthUser.getOauthId());
        bind.setOauthUsername(oauthUser.getUsername());
        bind.setOauthEmail(oauthUser.getEmail());
        bind.setOauthAvatar(oauthUser.getAvatar());
        bind.setAccessToken(accessToken);
        bind.setBindTime(new Date());
        
        userOauthBindMapper.insert(bind);
    }
    
    /**
     * 解绑OAuth2账号
     */
    public void unbindOAuth(String provider) throws StatusFailException {
        AccountProfile userRolesVo = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        if (userRolesVo == null) {
            throw new StatusFailException("请先登录");
        }
        
        QueryWrapper<UserOauthBind> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", userRolesVo.getUid())
               .eq("provider", provider);
        
        int result = userOauthBindMapper.delete(wrapper);
        if (result == 0) {
            throw new StatusFailException("您未绑定该平台账号");
        }
    }
    
    /**
     * 获取用户的OAuth2绑定列表
     */
    public List<OAuth2BindVO> getUserOAuthBindings() {
        AccountProfile userRolesVo = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        if (userRolesVo == null) {
            return new ArrayList<>();
        }
        
        return userOauthBindMapper.getUserOAuthBindings(userRolesVo.getUid());
    }
    
    /**
     * 获取所有可用的OAuth2提供商
     */
    public List<OAuth2BindVO> getAvailableProviders() {
        return userOauthBindMapper.getAvailableOAuthProviders();
    }
    
    /**
     * 获取OAuth配置
     */
    private OauthConfig getOAuthConfig(String provider) {
        QueryWrapper<OauthConfig> wrapper = new QueryWrapper<>();
        wrapper.eq("provider", provider)
               .eq("enabled", true);
        return oauthConfigMapper.selectOne(wrapper);
    }
    
    /**
     * 处理Telegram登录
     */
    @Transactional(rollbackFor = Exception.class)
    public UserInfoVO handleTelegramCallback(OAuth2LoginDTO loginDTO, 
                                            HttpServletRequest request, 
                                            HttpServletResponse response) 
            throws StatusFailException, StatusForbiddenException {
        
        // 获取Telegram配置
        OauthConfig config = getOAuthConfig("telegram");
        if (config == null || !config.getEnabled()) {
            throw new StatusFailException("Telegram登录未启用");
        }
        
        // 验证Telegram数据
        Map<String, String> authData = new HashMap<>();
        authData.put("id", loginDTO.getTelegramId());
        authData.put("username", loginDTO.getTelegramUsername());
        authData.put("first_name", loginDTO.getTelegramFirstName());
        authData.put("last_name", loginDTO.getTelegramLastName());
        authData.put("photo_url", loginDTO.getTelegramPhotoUrl());
        authData.put("auth_date", loginDTO.getTelegramAuthDate());
        authData.put("hash", loginDTO.getTelegramHash());
        
        // 使用bot token验证
        String botToken = config.getClientSecret(); // 将bot token存储在client_secret字段
        if (!telegramOAuth2Provider.verifyTelegramAuth(authData, botToken)) {
            throw new StatusForbiddenException("Telegram认证数据验证失败");
        }
        
        // 构建用户信息
        OAuth2UserInfoVO oauthUser = telegramOAuth2Provider.buildUserInfoFromTelegram(authData);
        
        // 查找是否已绑定
        QueryWrapper<UserOauthBind> bindWrapper = new QueryWrapper<>();
        bindWrapper.eq("provider", "telegram")
                   .eq("oauth_id", oauthUser.getOauthId());
        UserOauthBind oauthBind = userOauthBindMapper.selectOne(bindWrapper);
        
        UserInfo userInfo;
        
        if (oauthBind != null) {
            // 已绑定，直接登录
            userInfo = userInfoEntityService.getById(oauthBind.getUid());
            if (userInfo == null) {
                throw new StatusFailException("用户信息不存在");
            }
            
            // 更新最后登录时间
            oauthBind.setLastLoginTime(new Date());
            userOauthBindMapper.updateById(oauthBind);
        } else {
            // 未绑定，创建新用户
            userInfo = createOrBindUser("telegram", oauthUser, "telegram_auth");
        }
        
        // 检查用户状态
        if (userInfo.getStatus() != 0) {
            throw new StatusFailException("该账户已被封禁，请联系管理员进行处理！");
        }
        
        // 生成JWT token
        String jwt = jwtUtils.generateToken(userInfo.getUuid());
        response.setHeader("Authorization", jwt);
        response.setHeader("Access-Control-Expose-Headers", "Authorization");
        
        // 记录会话
        sessionEntityService.save(new Session()
                .setUid(userInfo.getUuid())
                .setIp(IpUtils.getUserIpAddr(request))
                .setUserAgent(request.getHeader("User-Agent")));
        
        // 构建返回信息
        UserInfoVO userInfoVO = buildUserInfoVO(userInfo);
        
        return userInfoVO;
    }
    
    /**
     * 构建用户信息VO
     */
    private UserInfoVO buildUserInfoVO(UserInfo userInfo) {
        UserInfoVO userInfoVO = new UserInfoVO();
        BeanUtil.copyProperties(userInfo, userInfoVO, "password");
        userInfoVO.setUid(userInfo.getUuid());
        
        // 获取角色列表
        List<Role> roles = userRoleEntityService.getRolesByUid(userInfo.getUuid());
        userInfoVO.setRoleList(roles.stream().map(Role::getRole).collect(Collectors.toList()));
        
        return userInfoVO;
    }
}