package top.hcode.hoj.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;
import top.hcode.hoj.pojo.entity.user.OauthConfig;

/**
 * OAuth配置Mapper接口
 * 
 * @Author: Himit_ZH
 * @Date: 2024/1/10
 */
@Mapper
@Repository
public interface OauthConfigMapper extends BaseMapper<OauthConfig> {
}