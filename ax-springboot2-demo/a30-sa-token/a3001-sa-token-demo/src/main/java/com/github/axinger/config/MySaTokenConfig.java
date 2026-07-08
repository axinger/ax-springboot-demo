package com.github.axinger.config;

import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.stp.StpLogic;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.mapper.SysRoleMapper;
import com.github.axinger.mapper.SysRoleMenuMapper;
import com.github.axinger.mapper.SysUserMapper;
import com.github.axinger.mapper.SysUserRoleMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Sa-Token 配置 + MyBatis Mapper 扫描
 */
@Configuration
@MapperScan(basePackages = "com.github.axinger.mapper")
public class MySaTokenConfig {

    @Bean
    public StpLogic getStpLogicJwt() {
        return new StpLogicJwtForSimple();
    }
}
