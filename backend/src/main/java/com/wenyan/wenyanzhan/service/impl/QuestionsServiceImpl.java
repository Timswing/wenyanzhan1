package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.mapper.QuestionsMapper;
import com.wenyan.wenyanzhan.service.QuestionsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QuestionsServiceImpl extends ServiceImpl<QuestionsMapper, Questions> implements QuestionsService {

    @Override
    public IPage<Questions> selectPageWithCondition(Page<Questions> page, Long bankId, Long unitId, String questionType, Integer difficulty, Integer status) {
        return baseMapper.selectPageWithCondition(page, bankId, unitId, questionType, difficulty, status);
    }

    @Override
    public List<Questions> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<Questions> selectByBankId(Long bankId) {
        return baseMapper.selectByBankId(bankId);
    }

    @Override
    public List<Questions> selectByQuestionType(String questionType) {
        return baseMapper.selectByQuestionType(questionType);
    }

    @Override
    public List<Questions> selectByBankIdOrderByDifficulty(Long bankId) {
        return baseMapper.selectByBankIdOrderByDifficulty(bankId);
    }

    @Override
    public List<Questions> selectByKnowledgePointId(Long knowledgePointId) {
        return baseMapper.selectByKnowledgePointId(knowledgePointId);
    }

    @Override
    public List<Questions> selectByUnitId(Long unitId) {
        return baseMapper.selectByUnitId(unitId);
    }

    @Override
    public int countByBankId(Long bankId) {
        return baseMapper.countByBankId(bankId);
    }

    @Override
    public int deleteByBankId(Long bankId) {
        return baseMapper.deleteByBankId(bankId);
    }

    @Override
    public int softDeleteById(Long id) {
        return baseMapper.softDeleteById(id);
    }

    @Override
    public int softDeleteByIds(List<Long> ids) {
        return baseMapper.softDeleteByIds(ids);
    }

    @Override
    public int insertBatch(List<Questions> list) {
        return baseMapper.insertBatch(list);
    }
}
