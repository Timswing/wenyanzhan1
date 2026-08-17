package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.ReviewTasks;
import com.wenyan.wenyanzhan.mapper.ReviewTasksMapper;
import com.wenyan.wenyanzhan.service.ReviewTasksService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewTasksServiceImpl extends ServiceImpl<ReviewTasksMapper, ReviewTasks> implements ReviewTasksService {

    @Override
    public IPage<ReviewTasks> selectPageWithCondition(Page<ReviewTasks> page, Long userId, Integer status, String objectType) {
        return baseMapper.selectPageWithCondition(page, userId, status, objectType);
    }

    @Override
    public List<ReviewTasks> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<ReviewTasks> selectByUserId(Long userId) {
        return baseMapper.selectByUserId(userId);
    }

    @Override
    public List<ReviewTasks> selectPendingByUserIdOrderByDueAt(Long userId) {
        return baseMapper.selectPendingByUserIdOrderByDueAt(userId);
    }

    @Override
    public int updateStatusById(Long id, Integer status) {
        return baseMapper.updateStatusById(id, status);
    }

    @Override
    public int updateExpiredStatus(LocalDateTime beforeTime) {
        return baseMapper.updateExpiredStatus(beforeTime);
    }

    @Override
    public int countByUserIdAndStatus(Long userId, Integer status) {
        return baseMapper.countByUserIdAndStatus(userId, status);
    }

    @Override
    public int deleteByUserId(Long userId) {
        return baseMapper.deleteByUserId(userId);
    }

    @Override
    public int softDeleteById(Long id) {
        return baseMapper.softDeleteById(id);
    }
}
