package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.mapper.UserWordProgressMapper;
import com.wenyan.wenyanzhan.service.UserWordProgressService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserWordProgressServiceImpl extends ServiceImpl<UserWordProgressMapper, UserWordProgress> implements UserWordProgressService {

    @Override
    public IPage<UserWordProgress> selectPageWithCondition(Page<UserWordProgress> page, Long userId, Integer isWeak, Integer status) {
        return baseMapper.selectPageWithCondition(page, userId, isWeak, status);
    }

    @Override
    public List<UserWordProgress> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<UserWordProgress> selectByUserId(Long userId) {
        return baseMapper.selectByUserId(userId);
    }

    @Override
    public List<UserWordProgress> selectWeakByUserId(Long userId) {
        return baseMapper.selectWeakByUserId(userId);
    }

    @Override
    public UserWordProgress selectByUserIdAndWordId(Long userId, Long wordId) {
        return baseMapper.selectByUserIdAndWordId(userId, wordId);
    }

    @Override
    public List<UserWordProgress> selectDueReviewByUserId(Long userId, LocalDateTime beforeTime) {
        return baseMapper.selectDueReviewByUserId(userId, beforeTime);
    }

    @Override
    public int countMasteredByUserId(Long userId) {
        return baseMapper.countMasteredByUserId(userId);
    }

    @Override
    public int countByUserId(Long userId) {
        return baseMapper.countByUserId(userId);
    }

    @Override
    public int updateProgress(Long userId, Long wordId, Integer mastery, Integer isWeak,
                              Integer errorCount, Integer streak,
                              LocalDateTime lastLearnedAt, LocalDateTime nextReviewAt,
                              Integer reviewIntervalDays, Integer status) {
        return baseMapper.updateProgress(userId, wordId, mastery, isWeak, errorCount, streak,
                lastLearnedAt, nextReviewAt, reviewIntervalDays, status);
    }

    @Override
    public int incrementLearnCount(Long userId, Long wordId, LocalDateTime now) {
        return baseMapper.incrementLearnCount(userId, wordId, now);
    }

    @Override
    public int deleteByUserId(Long userId) {
        return baseMapper.deleteByUserId(userId);
    }

    @Override
    public int deleteByWordId(Long wordId) {
        return baseMapper.deleteByWordId(wordId);
    }
}
