package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;
import com.wenyan.wenyanzhan.mapper.PracticeAttemptsMapper;
import com.wenyan.wenyanzhan.service.PracticeAttemptsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PracticeAttemptsServiceImpl extends ServiceImpl<PracticeAttemptsMapper, PracticeAttempts> implements PracticeAttemptsService {

    @Override
    public IPage<PracticeAttempts> selectPageWithCondition(Page<PracticeAttempts> page, Long sessionId, Long questionId, Integer isCorrect) {
        return baseMapper.selectPageWithCondition(page, sessionId, questionId, isCorrect);
    }

    @Override
    public List<PracticeAttempts> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<PracticeAttempts> selectBySessionId(Long sessionId) {
        return baseMapper.selectBySessionId(sessionId);
    }

    @Override
    public List<PracticeAttempts> selectByQuestionId(Long questionId) {
        return baseMapper.selectByQuestionId(questionId);
    }

    @Override
    public int countBySessionId(Long sessionId) {
        return baseMapper.countBySessionId(sessionId);
    }

    @Override
    public int countCorrectBySessionId(Long sessionId) {
        return baseMapper.countCorrectBySessionId(sessionId);
    }

    @Override
    public int deleteBySessionId(Long sessionId) {
        return baseMapper.deleteBySessionId(sessionId);
    }

    @Override
    public int insertBatch(List<PracticeAttempts> list) {
        return baseMapper.insertBatch(list);
    }
}
