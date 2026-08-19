package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import com.wenyan.wenyanzhan.mapper.WrongQuestionsMapper;
import com.wenyan.wenyanzhan.service.WrongQuestionsService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WrongQuestionsServiceImpl extends ServiceImpl<WrongQuestionsMapper, WrongQuestions> implements WrongQuestionsService {

    @Override
    public IPage<WrongQuestions> selectPageWithCondition(Page<WrongQuestions> page, Long userId, Integer isConsolidated) {
        return baseMapper.selectPageWithCondition(page, userId, isConsolidated);
    }

    @Override
    public List<WrongQuestions> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<WrongQuestions> selectByUserId(Long userId) {
        return baseMapper.selectByUserId(userId);
    }

    @Override
    public List<WrongQuestions> selectByUserIdOrderByLastWrongAtDesc(Long userId) {
        return baseMapper.selectByUserIdOrderByLastWrongAtDesc(userId);
    }

    @Override
    public WrongQuestions selectByUserIdAndQuestionId(Long userId, Long questionId) {
        return baseMapper.selectByUserIdAndQuestionId(userId, questionId);
    }

    @Override
    public int incrementWrongCount(Long userId, Long questionId, LocalDateTime lastWrongAt) {
        return baseMapper.incrementWrongCount(userId, questionId, lastWrongAt);
    }

    @Override
    public int incrementCorrectCount(Long userId, Long questionId) {
        return baseMapper.incrementCorrectCount(userId, questionId);
    }

    @Override
    public int updateConsolidatedStatus(Long id, Integer isConsolidated) {
        return baseMapper.updateConsolidatedStatus(id, isConsolidated);
    }

    @Override
    public int countByUserId(Long userId) {
        return baseMapper.countByUserId(userId);
    }

    @Override
    public int deleteByUserId(Long userId) {
        return baseMapper.deleteByUserId(userId);
    }

    @Override
    public int deleteByQuestionId(Long questionId) {
        return baseMapper.deleteByQuestionId(questionId);
    }
}
