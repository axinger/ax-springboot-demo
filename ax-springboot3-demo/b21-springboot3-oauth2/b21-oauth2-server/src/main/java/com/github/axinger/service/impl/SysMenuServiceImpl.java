package com.github.axinger.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.axinger.entity.SysMenu;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.service.SysMenuService;
import org.springframework.stereotype.Service;

/**
 * 菜单权限服务实现类
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {
}
