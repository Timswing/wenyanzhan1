package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.UserPreferences;
import com.wenyan.wenyanzhan.mapper.UserPreferencesMapper;
import com.wenyan.wenyanzhan.service.UserPreferencesService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserPreferencesServiceImpl extends ServiceImpl<UserPreferencesMapper, UserPreferences> implements UserPreferencesService {

    @Override
    public IPage<UserPreferences> selectPageWithCondition(Page<UserPreferences> page, Long userId, String theme) {
        return baseMapper.selectPageWithCondition(page, userId, theme);
    }

    @Override
    public List<UserPreferences> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public UserPreferences selectByUserId(Long userId) {
        return baseMapper.selectByUserId(userId);
    }

    @Override
    public int deleteByUserId(Long userId) {
        return baseMapper.deleteByUserId(userId);
    }
}
