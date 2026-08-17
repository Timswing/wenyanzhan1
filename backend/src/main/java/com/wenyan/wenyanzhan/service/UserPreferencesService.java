package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.UserPreferences;

import java.util.List;

public interface UserPreferencesService extends IService<UserPreferences> {

    /**
     * 条件分页查询用户偏好
     */
    IPage<UserPreferences> selectPageWithCondition(Page<UserPreferences> page, Long userId, String theme);

    /**
     * 根据ID列表批量查询用户偏好
     */
    List<UserPreferences> selectByIds(List<Long> ids);

    /**
     * 根据用户ID查询用户偏好
     */
    UserPreferences selectByUserId(Long userId);

    /**
     * 根据用户ID删除偏好（用户注销时用）
     */
    int deleteByUserId(Long userId);
}
