package top.hcode.hoj.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import top.hcode.hoj.pojo.entity.user.UserOauthBind;
import top.hcode.hoj.pojo.vo.OAuth2BindVO;

import java.util.List;

/**
 * OAuth2绑定Mapper接口
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Mapper
@Repository
public interface UserOauthBindMapper extends BaseMapper<UserOauthBind> {
    
    /**
     * 获取用户的OAuth2绑定列表
     * @param uid 用户ID
     * @return 绑定列表
     */
    @Select("SELECT " +
            "b.provider, " +
            "c.provider_name, " +
            "b.oauth_username, " +
            "b.oauth_email, " +
            "b.oauth_avatar, " +
            "b.bind_time, " +
            "b.last_login_time, " +
            "c.icon_class, " +
            "c.button_color, " +
            "TRUE as is_bind " +
            "FROM user_oauth_bind b " +
            "LEFT JOIN oauth_config c ON b.provider = c.provider " +
            "WHERE b.uid = #{uid} " +
            "ORDER BY c.sort_order")
    List<OAuth2BindVO> getUserOAuthBindings(@Param("uid") String uid);
    
    /**
     * 获取所有可用的OAuth2配置
     * @return 配置列表
     */
    @Select("SELECT " +
            "provider, " +
            "provider_name, " +
            "icon_class, " +
            "button_color, " +
            "FALSE as is_bind " +
            "FROM oauth_config " +
            "WHERE enabled = 1 " +
            "ORDER BY sort_order")
    List<OAuth2BindVO> getAvailableOAuthProviders();
}