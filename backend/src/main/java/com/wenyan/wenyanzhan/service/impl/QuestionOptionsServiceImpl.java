package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.mapper.QuestionOptionsMapper;
import com.wenyan.wenyanzhan.service.QuestionOptionsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QuestionOptionsServiceImpl extends ServiceImpl<QuestionOptionsMapper, QuestionOptions> implements QuestionOptionsService {

    @Override
    public IPage<QuestionOptions> selectPageWithCondition(Page<QuestionOptions> page, Long questionId, Integer isCorrect) {
        return baseMapper.selectPageWithCondition(page, questionId, isCorrect);
    }

    @Override
    public List<QuestionOptions> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<QuestionOptions> selectByQuestionId(Long questionId) {
        return baseMapper.selectByQuestionId(questionId);
    }

    @Override
    public List<QuestionOptions> selectByQuestionIdOrderBySequence(Long questionId) {
        return baseMapper.selectByQuestionIdOrderBySequence(questionId);
    }

    @Override
    public int deleteByQuestionId(Long questionId) {
        return baseMapper.deleteByQuestionId(questionId);
    }

    @Override
    public int countByQuestionId(Long questionId) {
        return baseMapper.countByQuestionId(questionId);
    }

    @Override
    public int insertBatch(List<QuestionOptions> list) {
        return baseMapper.insertBatch(list);
    }
}
