package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.mapper.PracticeSessionsMapper;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PracticeSessionsServiceImpl extends ServiceImpl<PracticeSessionsMapper, PracticeSessions> implements PracticeSessionsService {

    @Override
    public IPage<PracticeSessions> selectPageWithCondition(Page<PracticeSessions> page, Long userId, Long bankId, Integer mode, Integer status) {
        return baseMapper.selectPageWithCondition(page, userId, bankId, mode, status);
    }

    @Override
    public List<PracticeSessions> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<PracticeSessions> selectByUserId(Long userId) {
        return baseMapper.selectByUserId(userId);
    }

    @Override
    public List<PracticeSessions> selectByBankId(Long bankId) {
        return baseMapper.selectByBankId(bankId);
    }

    @Override
    public int updateStatusById(Long id, Integer status) {
        return baseMapper.updateStatusById(id, status);
    }

    @Override
    public int countByUserIdAndStatus(Long userId, Integer status) {
        return baseMapper.countByUserIdAndStatus(userId, status);
    }

    @Override
    public int softDeleteByUserId(Long userId) {
        return baseMapper.softDeleteByUserId(userId);
    }

    @Override
    public int softDeleteById(Long id) {
        return baseMapper.softDeleteById(id);
    }

    @Override
    public int insertBatch(List<PracticeSessions> list) {
        return baseMapper.insertBatch(list);
    }
}
